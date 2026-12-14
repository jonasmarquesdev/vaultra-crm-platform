package com.vaultra.crm.messaging;

import com.vaultra.crm.common.domain.TenantScopedEntity;
import com.vaultra.crm.messaging.MessageEnums.MessageDirection;
import com.vaultra.crm.messaging.MessageEnums.MessageStatus;
import com.vaultra.crm.messaging.MessageEnums.MessageType;
import com.vaultra.crm.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "messages")
public class Message extends TenantScopedEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conversation_id", nullable = false)
    private Conversation conversation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private MessageDirection direction;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private MessageType type;

    @Column(columnDefinition = "text")
    private String body;

    /** Id da mensagem na Meta ({@code wamid...}); garante idempotência dos webhooks. */
    @Column(name = "external_id", unique = true, length = 128)
    private String externalId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private MessageStatus status;

    @Column(name = "error_message", length = 500)
    private String errorMessage;

    /** Usuário que enviou (apenas mensagens OUTBOUND). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sent_by_id")
    private User sentBy;

    /** Momento em que a mensagem aconteceu no WhatsApp (pode diferir de {@code createdAt}). */
    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected Message() {
    }

    public static Message inbound(Conversation conversation, MessageType type, String body, String externalId,
                                  Instant occurredAt) {
        Message message = new Message(conversation, MessageDirection.INBOUND, type, body, occurredAt);
        message.externalId = externalId;
        message.status = MessageStatus.RECEIVED;
        return message;
    }

    public static Message outbound(Conversation conversation, MessageType type, String body, User sentBy) {
        Message message = new Message(conversation, MessageDirection.OUTBOUND, type, body, Instant.now());
        message.sentBy = sentBy;
        message.status = MessageStatus.PENDING;
        return message;
    }

    private Message(Conversation conversation, MessageDirection direction, MessageType type, String body,
                    Instant occurredAt) {
        super(conversation.getTenantId());
        this.conversation = conversation;
        this.direction = direction;
        this.type = type;
        this.body = body;
        this.occurredAt = occurredAt;
    }

    public void markSent(String externalId) {
        this.externalId = externalId;
        this.status = MessageStatus.SENT;
    }

    public void markFailed(String error) {
        this.status = MessageStatus.FAILED;
        this.errorMessage = error == null ? null : error.length() > 500 ? error.substring(0, 500) : error;
    }

    /** @return {@code true} se o status mudou. */
    public boolean applyDeliveryStatus(MessageStatus next, String error) {
        if (!status.canTransitionTo(next)) {
            return false;
        }
        if (next == MessageStatus.FAILED) {
            markFailed(error);
        } else {
            status = next;
        }
        return true;
    }

    public Conversation getConversation() {
        return conversation;
    }

    public MessageDirection getDirection() {
        return direction;
    }

    public MessageType getType() {
        return type;
    }

    public String getBody() {
        return body;
    }

    public String getExternalId() {
        return externalId;
    }

    public MessageStatus getStatus() {
        return status;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public User getSentBy() {
        return sentBy;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }
}
