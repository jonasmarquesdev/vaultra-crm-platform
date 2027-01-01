package com.vaultra.crm.lead;

import com.vaultra.crm.catalog.CatalogDtos.CatalogRef;
import com.vaultra.crm.common.Uf;
import com.vaultra.crm.common.web.UserRef;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class LeadDtos {

    private LeadDtos() {
    }

    /**
     * Cadastro/edição (substituição completa). {@code ownerId} nulo mantém o responsável atual; os demais campos
     * opcionais nulos ficam vazios, inclusive o interesse.
     */
    public record LeadRequest(
            @NotBlank @Size(max = 160) String name,
            @Size(max = 32) String phone,
            @Email @Size(max = 254) String email,
            @Size(max = 80) String occupation,
            @Size(max = 80) String city,
            Uf state,
            @NotNull LeadSource source,
            LeadStatus status,
            @Size(max = 5000) String notes,
            UUID ownerId,
            UUID interestId,
            ClientType clientType,
            @DecimalMin("0.00") @Digits(integer = 12, fraction = 2) BigDecimal estimatedValue,
            LeadTimeframe timeframe
    ) {
    }

    /** @param lastContactAt última interação, mensagem do WhatsApp ou negócio ganho; nulo se nunca houve contato. */
    public record LeadResponse(
            UUID id,
            String name,
            String phone,
            String email,
            String occupation,
            String city,
            Uf state,
            LeadSource source,
            LeadStatus status,
            String notes,
            UserRef owner,
            CatalogRef interest,
            ClientType clientType,
            BigDecimal estimatedValue,
            LeadTimeframe timeframe,
            Instant lastContactAt,
            Instant createdAt,
            Instant updatedAt
    ) {

        public static LeadResponse of(Lead lead, Instant lastContactAt) {
            return new LeadResponse(lead.getId(), lead.getName(), lead.getPhone(), lead.getEmail(),
                    lead.getOccupation(), lead.getCity(), lead.getState(), lead.getSource(), lead.getStatus(),
                    lead.getNotes(), UserRef.of(lead.getOwner()), CatalogRef.of(lead.getInterest()),
                    lead.getClientType(), lead.getEstimatedValue(), lead.getTimeframe(), lastContactAt,
                    lead.getCreatedAt(), lead.getUpdatedAt());
        }
    }

    /**
     * Totais de leads que a pessoa vê, sem filtro nem busca.
     *
     * @param total         todos.
     * @param newLast30Days cadastrados nos últimos 30 dias de calendário, contando hoje.
     */
    public record LeadSummary(long total, long newLast30Days) {
    }

    /** Evento SSE {@code lead.updated}. */
    public record LeadChange(UUID id) {
    }

    /** Evento SSE {@code lead.received}. {@code conversationId} é nulo no lead que veio do formulário do site. */
    public record LeadReceived(UUID id, UUID conversationId) {
    }

    public record LeadRef(UUID id, String name) {

        public static LeadRef of(Lead lead) {
            return lead == null ? null : new LeadRef(lead.getId(), lead.getName());
        }
    }
}
