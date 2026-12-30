package com.vaultra.crm.messaging.presence;

import com.vaultra.crm.common.exception.NotFoundException;
import com.vaultra.crm.messaging.ConversationRepository;
import com.vaultra.crm.messaging.presence.PresenceBoard.Room;
import com.vaultra.crm.messaging.presence.PresenceBoard.Tab;
import com.vaultra.crm.messaging.presence.PresenceDtos.ConversationViewer;
import com.vaultra.crm.messaging.presence.PresenceDtos.ConversationViewers;
import com.vaultra.crm.realtime.RealtimeEvent;
import com.vaultra.crm.security.AuthenticatedUser;
import com.vaultra.crm.user.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Quem da equipe está com cada conversa aberta e quem está escrevendo nela. A tela avisa ao abrir, ao começar e ao
 * parar de digitar, ao sair e, enquanto a conversa estiver à vista, a cada 20 s. Só quem está na mesma conversa recebe
 * as mudanças.
 */
@Service
public class PresenceService {

    /** Dois avisos perdidos, com folga: cobre o navegador que fechou sem avisar e a aba que ficou escondida. */
    private static final Duration TIME_TO_LIVE = Duration.ofSeconds(50);

    private final PresenceBoard board = new PresenceBoard();
    private final ConversationRepository conversationRepository;
    private final UserRepository userRepository;
    private final TransactionTemplate transactionTemplate;
    private final ApplicationEventPublisher events;

    public PresenceService(ConversationRepository conversationRepository, UserRepository userRepository,
                           TransactionTemplate transactionTemplate, ApplicationEventPublisher events) {
        this.conversationRepository = conversationRepository;
        this.userRepository = userRepository;
        this.transactionTemplate = transactionTemplate;
        this.events = events;
    }

    /** O banco só é consultado quando a aba abre a conversa; a renovação fica na memória. */
    public ConversationViewers enter(AuthenticatedUser user, UUID conversationId, String tabId, boolean typing) {
        Tab tab = new Tab(user.tenantId(), user.userId(), tabId);
        Room room = new Room(user.tenantId(), conversationId);
        String name = board.nameIn(tab, room)
                .orElseGet(() -> transactionTemplate.execute(status -> authorize(user, conversationId)));

        board.enter(tab, room, name, typing, Instant.now()).forEach(changed -> tellOthers(changed, user.userId()));
        return board.viewers(room);
    }

    public void leave(AuthenticatedUser user, UUID conversationId, String tabId) {
        Room room = new Room(user.tenantId(), conversationId);
        if (board.leave(new Tab(user.tenantId(), user.userId(), tabId), room)) {
            tellOthers(room, user.userId());
        }
    }

    @Scheduled(fixedDelay = 10_000)
    public void forgetSilentTabs() {
        board.expire(Instant.now().minus(TIME_TO_LIVE)).forEach(room -> tellOthers(room, null));
    }

    /** Confere se a conversa é da empresa e devolve o nome a mostrar para os colegas. */
    private String authorize(AuthenticatedUser user, UUID conversationId) {
        if (!conversationRepository.existsByIdAndTenantId(conversationId, user.tenantId())) {
            throw new NotFoundException("Conversa");
        }
        return userRepository.findById(user.userId()).orElseThrow(() -> new NotFoundException("Usuário")).getName();
    }

    /** @param actorId quem causou a mudança, e já a recebe na resposta; nulo se foi o tempo que passou */
    private void tellOthers(Room room, UUID actorId) {
        ConversationViewers current = board.viewers(room);
        current.viewers().stream().map(ConversationViewer::id).filter(id -> !id.equals(actorId))
                .forEach(id -> events.publishEvent(RealtimeEvent.toUser(room.tenantId(), id,
                        RealtimeEvent.CONVERSATION_PRESENCE, current)));
    }
}
