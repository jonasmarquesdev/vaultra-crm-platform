package com.vaultra.crm.realtime;

import com.vaultra.crm.security.AuthenticatedUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * Mantém as conexões SSE abertas por empresa e distribui eventos a todos dela ou só ao destinatário do evento.
 * <p>
 * Limitação conhecida: o registro é em memória, então funciona com uma única instância da API. Para escalar
 * horizontalmente, publique os eventos em um canal compartilhado (Postgres LISTEN/NOTIFY ou Redis Pub/Sub)
 * e faça cada instância repassar aos seus clientes.
 */
@Component
public class RealtimeHub {

    private static final Logger log = LoggerFactory.getLogger(RealtimeHub.class);
    private static final long EMITTER_TIMEOUT_MS = Duration.ofMinutes(30).toMillis();

    private final Map<UUID, Set<Connection>> connectionsByTenant = new ConcurrentHashMap<>();

    public SseEmitter subscribe(AuthenticatedUser user) {
        SseEmitter emitter = new SseEmitter(EMITTER_TIMEOUT_MS);
        Connection connection = new Connection(user.userId(), emitter);
        Set<Connection> connections = connectionsByTenant.computeIfAbsent(user.tenantId(),
                id -> new CopyOnWriteArraySet<>());
        connections.add(connection);

        Runnable remove = () -> connections.remove(connection);
        emitter.onCompletion(remove);
        emitter.onTimeout(remove);
        emitter.onError(error -> remove.run());

        try {
            emitter.send(SseEmitter.event().name("ready").data("ok"));
        } catch (IOException e) {
            remove.run();
        }
        return emitter;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onEvent(RealtimeEvent event) {
        Set<Connection> connections = connectionsByTenant.get(event.tenantId());
        if (connections == null) {
            return;
        }
        for (Connection connection : connections) {
            if (event.recipientId() != null && !event.recipientId().equals(connection.userId())) {
                continue;
            }
            try {
                connection.emitter().send(SseEmitter.event().name(event.name()).data(event.payload()));
            } catch (IOException | IllegalStateException e) {
                connections.remove(connection);
                log.debug("Conexão SSE encerrada pelo cliente: {}", e.getMessage());
            }
        }
    }

    /**
     * Encerra os streams no desligamento. Sem isso o shutdown gracioso do servidor espera as conexões SSE
     * (que ficam abertas por até 30 min) até estourar o timeout. Os clientes reconectam na nova instância.
     */
    @EventListener(ContextClosedEvent.class)
    public void completeAll() {
        connectionsByTenant.values()
                .forEach(connections -> connections.forEach(connection -> connection.emitter().complete()));
        connectionsByTenant.clear();
    }

    /** Comentário periódico para manter a conexão viva através de proxies e balanceadores. */
    @Scheduled(fixedRate = 25_000)
    public void heartbeat() {
        connectionsByTenant.values().forEach(connections -> connections.forEach(connection -> {
            try {
                connection.emitter().send(SseEmitter.event().comment("ping"));
            } catch (IOException | IllegalStateException e) {
                connections.remove(connection);
            }
        }));
    }

    private record Connection(UUID userId, SseEmitter emitter) {
    }
}
