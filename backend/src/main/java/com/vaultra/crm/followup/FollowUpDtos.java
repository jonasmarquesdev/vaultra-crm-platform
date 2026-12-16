package com.vaultra.crm.followup;

import com.vaultra.crm.common.web.UserRef;
import com.vaultra.crm.deal.DealDtos.DealRef;
import com.vaultra.crm.lead.LeadDtos.LeadRef;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class FollowUpDtos {

    private FollowUpDtos() {
    }

    /** Filtros da tela de follow-ups. "Hoje" usa o fuso horário da empresa. */
    public enum FollowUpFilter {
        TODAY,
        OVERDUE,
        UPCOMING,
        PENDING,
        DONE,
        ALL
    }

    public record FollowUpRequest(
            @NotBlank @Size(max = 160) String title,
            @Size(max = 5000) String description,
            @NotNull Instant dueAt,
            UUID leadId,
            UUID dealId,
            UUID assigneeId,
            /** Nulo = FOLLOW_UP. */
            FollowUpKind kind,
            /** Nulo = NONE (não se repete). */
            Recurrence recurrence
    ) {
    }

    /** Payload do evento SSE {@code follow-up.updated}: só ids; o cliente recarrega o que estiver vendo. */
    public record FollowUpChange(UUID id, UUID leadId) {

        public static FollowUpChange of(FollowUp followUp) {
            return new FollowUpChange(followUp.getId(), followUp.getLead() == null ? null : followUp.getLead().getId());
        }
    }

    public record FollowUpResponse(
            UUID id,
            String title,
            String description,
            Instant dueAt,
            FollowUpStatus status,
            Instant completedAt,
            boolean overdue,
            FollowUpKind kind,
            Recurrence recurrence,
            UserRef assignee,
            LeadRef lead,
            DealRef deal,
            Instant createdAt
    ) {

        public static FollowUpResponse of(FollowUp followUp, Instant now) {
            boolean overdue = followUp.getStatus() == FollowUpStatus.PENDING && followUp.getDueAt().isBefore(now);
            return new FollowUpResponse(followUp.getId(), followUp.getTitle(), followUp.getDescription(),
                    followUp.getDueAt(), followUp.getStatus(), followUp.getCompletedAt(), overdue,
                    followUp.getKind(), followUp.getRecurrence(), UserRef.of(followUp.getAssignee()), LeadRef.of(followUp.getLead()), DealRef.of(followUp.getDeal()),
                    followUp.getCreatedAt());
        }
    }
}
