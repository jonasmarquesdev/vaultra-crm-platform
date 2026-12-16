package com.vaultra.crm.interaction;

import com.vaultra.crm.common.web.UserRef;
import com.vaultra.crm.messaging.MessageEnums.MessageDirection;
import com.vaultra.crm.messaging.MessageEnums.MessageType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class InteractionDtos {

    private InteractionDtos() {
    }

    /** @param occurredAt quando aconteceu; nulo = agora. */
    public record InteractionRequest(
            @NotNull InteractionType type,
            @NotBlank @Size(max = 5000) String summary,
            Instant occurredAt
    ) {
    }

    /** Origem de um item da linha do tempo. */
    public enum TimelineSource {
        /** Registrado pela equipe no CRM. */
        INTERACTION,
        /** Mensagem de uma conversa do WhatsApp vinculada ao lead. */
        WHATSAPP
    }

    /**
     * Item da linha do tempo do lead/cliente. Para {@code INTERACTION} vem {@code type}; para {@code WHATSAPP},
     * {@code direction} e {@code messageType} ({@code summary} é nulo em mídias).
     */
    public record TimelineEntry(
            UUID id,
            TimelineSource source,
            InteractionType type,
            MessageDirection direction,
            MessageType messageType,
            String summary,
            Instant occurredAt,
            UserRef author
    ) {

        public static TimelineEntry of(Interaction interaction) {
            return new TimelineEntry(interaction.getId(), TimelineSource.INTERACTION, interaction.getType(), null, null,
                    interaction.getSummary(), interaction.getOccurredAt(), UserRef.of(interaction.getAuthor()));
        }
    }

    /** Payload do evento SSE {@code interaction.updated}. */
    public record InteractionChange(UUID id, UUID leadId) {
    }
}
