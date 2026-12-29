package com.vaultra.crm.messaging;

import com.vaultra.crm.common.web.UserRef;
import com.vaultra.crm.lead.LeadDtos.LeadRef;
import com.vaultra.crm.messaging.MessageEnums.ConversationStatus;
import com.vaultra.crm.messaging.MessageEnums.MessageDirection;
import com.vaultra.crm.messaging.MessageEnums.MessageStatus;
import com.vaultra.crm.messaging.MessageEnums.MessageType;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class ConversationDtos {

    private ConversationDtos() {
    }

    /** Abas da caixa de atendimento. {@code MINE}: abertas sob a responsabilidade de quem pergunta. */
    public enum ConversationFilter {
        ALL,
        OPEN,
        MINE,
        CLOSED
    }

    /** Quantidade de conversas nas abas Abertas e Minhas. */
    public record ConversationCounts(long open, long mine) {
    }

    public record ConversationSummary(
            UUID id,
            String contactName,
            String contactPhone,
            LeadRef lead,
            UserRef assignee,
            ConversationStatus status,
            String lastMessagePreview,
            Instant lastMessageAt,
            int unreadCount,
            boolean canSendFreeText
    ) {

        public static ConversationSummary of(Conversation conversation, Instant now) {
            return new ConversationSummary(conversation.getId(), conversation.getContactName(),
                    conversation.getContactWaId(), LeadRef.of(conversation.getLead()),
                    UserRef.of(conversation.getAssignee()), conversation.getStatus(),
                    conversation.getLastMessagePreview(), conversation.getLastMessageAt(),
                    conversation.getUnreadCount(), conversation.isWithinCustomerServiceWindow(now));
        }
    }

    public record MessageResponse(
            UUID id,
            UUID conversationId,
            MessageDirection direction,
            MessageType type,
            String body,
            MessageStatus status,
            String errorMessage,
            UserRef sentBy,
            Instant occurredAt
    ) {

        public static MessageResponse of(Message message) {
            return new MessageResponse(message.getId(), message.getConversation().getId(), message.getDirection(),
                    message.getType(), message.getBody(), message.getStatus(), message.getErrorMessage(),
                    UserRef.of(message.getSentBy()), message.getOccurredAt());
        }
    }

    /**
     * Envio de mensagem. {@code TEXT} exige {@code body}; {@code TEMPLATE} exige {@code templateName}
     * (obrigatório fora da janela de 24h).
     */
    public record SendMessageRequest(
            @NotNull MessageType type,
            @Size(max = 4096) String body,
            @Size(max = 512) String templateName,
            @Pattern(regexp = "^[a-z]{2}(_[A-Z]{2})?$") String languageCode
    ) {

        @AssertTrue(message = "Informe o texto (TEXT) ou o nome do template (TEMPLATE)")
        public boolean isPayloadValid() {
            return switch (type == null ? MessageType.OTHER : type) {
                case TEXT -> body != null && !body.isBlank();
                case TEMPLATE -> templateName != null && !templateName.isBlank();
                default -> false;
            };
        }
    }

    public record StartConversationRequest(@NotNull UUID leadId) {
    }

    public record AssignConversationRequest(@NotNull UUID assigneeId) {
    }
}
