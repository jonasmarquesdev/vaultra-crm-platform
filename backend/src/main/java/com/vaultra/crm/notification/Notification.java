package com.vaultra.crm.notification;

import com.vaultra.crm.common.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Notificação do sino, de um único destinatário. Os registros relacionados são guardados só pelo id: a tela precisa
 * apenas saber o que abrir, e o módulo não depende dos outros.
 */
@Entity
@Table(name = "notifications")
public class Notification extends TenantScopedEntity {

    @Column(name = "recipient_id", nullable = false, updatable = false)
    private UUID recipientId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 30)
    private NotificationType type;

    @Column(updatable = false, length = 160)
    private String subject;

    @Column(updatable = false)
    private String detail;

    @Column(updatable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(name = "lead_id", updatable = false)
    private UUID leadId;

    @Column(name = "deal_id", updatable = false)
    private UUID dealId;

    @Column(name = "follow_up_id", updatable = false)
    private UUID followUpId;

    @Column(name = "conversation_id", updatable = false)
    private UUID conversationId;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    @Column(name = "read_at")
    private Instant readAt;

    protected Notification() {
    }

    Notification(UUID tenantId, UUID recipientId, NotificationContent content) {
        super(tenantId);
        this.recipientId = recipientId;
        this.type = content.type();
        this.subject = content.subject();
        this.detail = content.detail();
        this.amount = content.amount();
        this.leadId = content.leadId();
        this.dealId = content.dealId();
        this.followUpId = content.followUpId();
        this.conversationId = content.conversationId();
        this.occurredAt = content.occurredAt();
    }

    void markAsRead(Instant now) {
        if (readAt == null) {
            readAt = now;
        }
    }

    public UUID getRecipientId() {
        return recipientId;
    }

    public NotificationType getType() {
        return type;
    }

    public String getSubject() {
        return subject;
    }

    public String getDetail() {
        return detail;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public UUID getLeadId() {
        return leadId;
    }

    public UUID getDealId() {
        return dealId;
    }

    public UUID getFollowUpId() {
        return followUpId;
    }

    public UUID getConversationId() {
        return conversationId;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public Instant getReadAt() {
        return readAt;
    }
}
