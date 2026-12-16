package com.vaultra.crm.realtime;

import java.util.UUID;

/**
 * Evento para os clientes conectados de uma empresa. Publicado via {@code ApplicationEventPublisher} e enviado
 * por SSE somente após o commit da transação (ver {@link RealtimeHub}).
 *
 * @param name nome do evento SSE (ex.: {@code message.created}, {@code message.status}, {@code conversation.updated})
 */
public record RealtimeEvent(UUID tenantId, String name, Object payload) {

    public static final String MESSAGE_CREATED = "message.created";
    public static final String MESSAGE_STATUS = "message.status";
    public static final String CONVERSATION_UPDATED = "conversation.updated";
    /** Interação registrada ou excluída no histórico de um lead/cliente. */
    public static final String INTERACTION_UPDATED = "interaction.updated";
    /** Tarefa/follow-up criada, alterada, concluída, reaberta ou excluída. */
    public static final String FOLLOW_UP_UPDATED = "follow-up.updated";
}
