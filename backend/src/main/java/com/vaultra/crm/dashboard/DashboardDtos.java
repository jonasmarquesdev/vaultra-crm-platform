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
     * {@code byInterest} não é afetado pelo filtro de interesse (é a comparação entre eles).
     * <p>
     * O período vale para o que acontece no tempo: leads novos e oportunidades ganhas e perdidas. O total de leads, o que
     * está em aberto e os follow-ups são a situação de agora.
     *
     * @param days           período pedido; nulo para todo o histórico.
     * @param newLeads       cadastrados no período (no histórico inteiro, todos).
     * @param conversionRate oportunidades ganhas ÷ oportunidades encerradas (ganhas + perdidas), de 0 a 1.
     */
    public record DashboardResponse(
            Integer days,
            long totalLeads,
            long newLeads,
            long openDeals,
            BigDecimal pipelineValue,
            long wonDeals,
            BigDecimal wonValue,
            long lostDeals,
            double conversionRate,
            long followUpsToday,
            long followUpsOverdue,
            List<StageMetric> dealsByStage,
            List<TeamMemberMetric> team,
            List<InterestMetric> byInterest
    ) {
    }

    /**
     * Leads novos e vendas ganhas no período por item do catálogo de interesses.
     *
     * @param interestId nulo na linha "Sem interesse" (leads sem interesse informado).
     */
    public record InterestMetric(UUID interestId, String name, boolean active, long leads, long wonDeals,
                                 BigDecimal wonValue) {
    }

    public record StageMetric(UUID stageId, String stageName, StageType type, int position, long count,
                              BigDecimal value) {
    }

    /**
     * @param userId nulo, como {@code name} e {@code role}, na última linha: o que não tem responsável ou é de quem saiu
     *               da equipe. Com ela, a soma das linhas é igual aos totais da empresa.
     * @param leads  leads novos no período.
     */
    public record TeamMemberMetric(
            UUID userId,
            String name,
            Role role,
            String jobTitle,
            long leads,
            long openDeals,
            long wonDeals,
            BigDecimal wonValue,
            long pendingFollowUps,
            long overdueFollowUps
    ) {
    }
}
