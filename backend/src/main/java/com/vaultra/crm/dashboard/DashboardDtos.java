package com.vaultra.crm.dashboard;

import com.vaultra.crm.pipeline.StageType;
import com.vaultra.crm.user.Role;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class DashboardDtos {

    private DashboardDtos() {
    }

    /**
     * Indicadores comerciais. Para ADMIN_EMPRESA cobrem toda a empresa e incluem {@code team};
     * para os demais perfis cobrem apenas os dados do próprio usuário e {@code team} vem vazio.
     *
     * @param conversionRate oportunidades ganhas ÷ oportunidades encerradas (ganhas + perdidas), de 0 a 1.
     */
    public record DashboardResponse(
            long totalLeads,
            long newLeadsLast30Days,
            long openDeals,
            BigDecimal pipelineValue,
            long wonDeals,
            BigDecimal wonValue,
            long lostDeals,
            double conversionRate,
            long followUpsToday,
            long followUpsOverdue,
            List<StageMetric> dealsByStage,
            List<TeamMemberMetric> team
    ) {
    }

    public record StageMetric(UUID stageId, String stageName, StageType type, int position, long count,
                              BigDecimal value) {
    }

    public record TeamMemberMetric(
            UUID userId,
            String name,
            Role role,
            long leads,
            long openDeals,
            long wonDeals,
            BigDecimal wonValue,
            long pendingFollowUps,
            long overdueFollowUps
    ) {
    }
}
