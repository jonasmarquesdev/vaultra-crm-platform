package com.vaultra.crm.deal;

import com.vaultra.crm.catalog.CatalogDtos.CatalogRef;
import com.vaultra.crm.common.web.UserRef;
import com.vaultra.crm.lead.LeadDtos.LeadRef;
import com.vaultra.crm.pipeline.StageType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class DealDtos {

    private DealDtos() {
    }

    public record DealRequest(
            @NotBlank @Size(max = 160) String title,
            @NotNull UUID leadId,
            UUID stageId,
            @NotNull @DecimalMin("0.00") @Digits(integer = 12, fraction = 2) BigDecimal value,
            LocalDate expectedCloseDate,
            UUID ownerId
    ) {
    }

    public record MoveStageRequest(@NotNull UUID stageId) {
    }

    public record DealResponse(
            UUID id,
            String title,
            BigDecimal value,
            UUID stageId,
            LeadRef lead,
            /** Interesse principal do lead (exibido no card e usado no filtro do funil). */
            CatalogRef interest,
            UserRef owner,
            LocalDate expectedCloseDate,
            Instant closedAt,
            Instant createdAt,
            Instant updatedAt
    ) {

        public static DealResponse of(Deal deal) {
            return new DealResponse(deal.getId(), deal.getTitle(), deal.getValue(), deal.getStage().getId(),
                    LeadRef.of(deal.getLead()), CatalogRef.of(deal.getLead().getInterest()),
                    UserRef.of(deal.getOwner()), deal.getExpectedCloseDate(),
                    deal.getClosedAt(), deal.getCreatedAt(), deal.getUpdatedAt());
        }
    }

    /** Resultado da busca global: já traz o nome da etapa, que fora do quadro não está carregado. */
    public record DealMatch(UUID id, String title, BigDecimal value, LeadRef lead, String stageName,
                            StageType stageType) {

        public static DealMatch of(Deal deal) {
            return new DealMatch(deal.getId(), deal.getTitle(), deal.getValue(), LeadRef.of(deal.getLead()),
                    deal.getStage().getName(), deal.getStage().getType());
        }
    }

    public record DealRef(UUID id, String title) {

        public static DealRef of(Deal deal) {
            return deal == null ? null : new DealRef(deal.getId(), deal.getTitle());
        }
    }
}
