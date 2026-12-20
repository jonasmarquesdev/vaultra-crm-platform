package com.vaultra.crm.notification;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * O que a notificação diz e o que ela abre, sem o destinatário. A tela monta o texto a partir do tipo.
 *
 * @param subject    de quem ou do que se trata (nome do lead, título da tarefa)
 * @param detail     complemento (prévia da mensagem, título da oportunidade)
 * @param occurredAt quando o fato aconteceu
 */
public record NotificationContent(NotificationType type, String subject, String detail, BigDecimal amount,
                                  UUID leadId, UUID dealId, UUID followUpId, UUID conversationId,
                                  Instant occurredAt) {

    private static final int SUBJECT_LENGTH = 160;
    private static final int DETAIL_LENGTH = 255;

    public NotificationContent {
        subject = truncate(subject, SUBJECT_LENGTH);
        detail = truncate(detail, DETAIL_LENGTH);
    }

    public static NotificationContent of(NotificationType type, String subject, String detail) {
        return new NotificationContent(type, subject, detail, null, null, null, null, null, Instant.now());
    }

    public NotificationContent withAmount(BigDecimal value) {
        return new NotificationContent(type, subject, detail, value, leadId, dealId, followUpId, conversationId,
                occurredAt);
    }

    public NotificationContent withLead(UUID id) {
        return new NotificationContent(type, subject, detail, amount, id, dealId, followUpId, conversationId,
                occurredAt);
    }

    public NotificationContent withDeal(UUID id) {
        return new NotificationContent(type, subject, detail, amount, leadId, id, followUpId, conversationId,
                occurredAt);
    }

    public NotificationContent withFollowUp(UUID id, Instant dueAt) {
        return new NotificationContent(type, subject, detail, amount, leadId, dealId, id, conversationId, dueAt);
    }

    public NotificationContent withConversation(UUID id) {
        return new NotificationContent(type, subject, detail, amount, leadId, dealId, followUpId, id, occurredAt);
    }

    private static String truncate(String value, int length) {
        return value == null || value.length() <= length ? value : value.substring(0, length);
    }
}
