package com.vaultra.crm.realtime;

import java.util.Objects;
import java.util.UUID;

/**
 * Evento para os clientes conectados de uma empresa ou, com {@code recipientId}, de uma única pessoa dela. Publicado
 * via {@code ApplicationEventPublisher} e enviado por SSE somente após o commit da transação (ver {@link RealtimeHub}).
 *
 * @param recipientId destinatário; nulo entrega a todos os conectados da empresa
 * @param name        nome do evento SSE (ex.: {@code message.created}, {@code message.status}, {@code conversation.updated})
 */
public record RealtimeEvent(UUID tenantId, UUID recipientId, String name, Object payload) {

    public static final String MESSAGE_CREATED = "message.created";
    public static final String MESSAGE_STATUS = "message.status";
    public static final String CONVERSATION_UPDATED = "conversation.updated";
    /** Quem está com a conversa aberta e quem está digitando. Só para quem também está nela. */
    public static final String CONVERSATION_PRESENCE = "conversation.presence";
    /** Interação registrada ou excluída no histórico de um lead/cliente. */
    public static final String INTERACTION_UPDATED = "interaction.updated";
    /** Tarefa/follow-up criada, alterada, concluída, reaberta ou excluída. */
    public static final String FOLLOW_UP_UPDATED = "follow-up.updated";
    /**
     * Lead cadastrado, alterado ou excluído. Leva só o id: o evento chega a toda a empresa, e o vendedor não vê os
     * leads dos colegas. Cada tela busca o que mostrar na API, que respeita a visibilidade.
     */
    public static final String LEAD_UPDATED = "lead.updated";
    /** Lead que nasceu sozinho, de uma mensagem de número novo ou do formulário do site. Sai junto com o {@link #LEAD_UPDATED}. */
    public static final String LEAD_RECEIVED = "lead.received";
    /** Notificação nova no sino. Só para o destinatário. */
    public static final String NOTIFICATION_CREATED = "notification.created";
    /** A pessoa marcou notificações como lidas, talvez em outra aba. Só para ela, sem conteúdo. */
    public static final String NOTIFICATION_READ = "notification.read";

    /** Evento para a empresa inteira. */
    public RealtimeEvent(UUID tenantId, String name, Object payload) {
        this(tenantId, null, name, payload);
    }

    /** Evento para uma pessoa, em todas as abas e aparelhos em que ela estiver conectada. */
    public static RealtimeEvent toUser(UUID tenantId, UUID recipientId, String name, Object payload) {
        return new RealtimeEvent(tenantId, Objects.requireNonNull(recipientId, "recipientId"), name, payload);
    }
}
