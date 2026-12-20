package com.vaultra.crm.notification;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class NotificationDtos {

    private NotificationDtos() {
    }

    /** Item da lista e conteúdo do evento SSE {@code notification.created}. */
    public record NotificationResponse(
            UUID id,
            NotificationType type,
            String subject,
            String detail,
            BigDecimal amount,
            UUID leadId,
            UUID dealId,
            UUID followUpId,
            UUID conversationId,
            Instant occurredAt,
            boolean read
    ) {

        static NotificationResponse of(Notification notification) {
            return new NotificationResponse(notification.getId(), notification.getType(), notification.getSubject(),
                    notification.getDetail(), notification.getAmount(), notification.getLeadId(),
                    notification.getDealId(), notification.getFollowUpId(), notification.getConversationId(),
                    notification.getOccurredAt(), notification.getReadAt() != null);
        }
    }

    public record UnreadCount(long unread) {
    }
}
