package com.vaultra.crm.realtime;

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
 * Mantém as conexões SSE abertas por empresa e distribui eventos.
 * <p>
 * Limitação conhecida: o registro é em memória, então funciona com uma única instância da API. Para escalar
 * horizontalmente, publique os eventos em um canal compartilhado (Postgres LISTEN/NOTIFY ou Redis Pub/Sub)
 * e faça cada instância repassar aos seus clientes.
 */
@Component
public class RealtimeHub {

    private static final Logger log = LoggerFactory.getLogger(RealtimeHub.class);
    private static final long EMITTER_TIMEOUT_MS = Duration.ofMinutes(30).toMillis();

    private final Map<UUID, Set<SseEmitter>> emittersByTenant = new ConcurrentHashMap<>();

    public SseEmitter subscribe(UUID tenantId) {
        SseEmitter emitter = new SseEmitter(EMITTER_TIMEOUT_MS);
        Set<SseEmitter> emitters = emittersByTenant.computeIfAbsent(tenantId, id -> new CopyOnWriteArraySet<>());
        emitters.add(emitter);

        Runnable remove = () -> emitters.remove(emitter);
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
        Set<SseEmitter> emitters = emittersByTenant.get(event.tenantId());
        if (emitters == null) {
            return;
        }
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().name(event.name()).data(event.payload()));
            } catch (IOException | IllegalStateException e) {
                emitters.remove(emitter);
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
        emittersByTenant.values().forEach(emitters -> emitters.forEach(SseEmitter::complete));
        emittersByTenant.clear();
    }

    /** Comentário periódico para manter a conexão viva através de proxies e balanceadores. */
    @Scheduled(fixedRate = 25_000)
    public void heartbeat() {
        emittersByTenant.values().forEach(emitters -> emitters.forEach(emitter -> {
            try {
                emitter.send(SseEmitter.event().comment("ping"));
            } catch (IOException | IllegalStateException e) {
                emitters.remove(emitter);
            }
        }));
    }
}
