package com.vaultra.crm.customer;

import com.vaultra.crm.catalog.CatalogDtos.CatalogRef;
import com.vaultra.crm.common.web.UserRef;
import com.vaultra.crm.followup.FollowUpKind;
import com.vaultra.crm.lead.ClientType;
import com.vaultra.crm.lead.LeadDtos.LeadRef;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class CustomerDtos {

    private CustomerDtos() {
    }

    /** Ordenação da lista de clientes. O padrão põe primeiro quem está há mais tempo sem contato. */
    public enum CustomerSort {
        LAST_CONTACT,
        NAME,
        CUSTOMER_SINCE,
        NEXT_TASK
    }

    public record NextTask(UUID id, String title, FollowUpKind kind, Instant dueAt, boolean overdue) {
    }

    /**
     * Cliente (lead convertido) com os dados de retenção.
     *
     * @param customerSince      primeiro fechamento ganho (nulo se virou cliente só pelo status).
     * @param lastContactAt      último contato: interação registrada, mensagem do WhatsApp ou o próprio fechamento.
     * @param daysWithoutContact dias desde o último contato (ou desde o cadastro, se nunca houve contato).
     */
    public record CustomerSummary(
            UUID id,
            String name,
            String phone,
            String email,
            CatalogRef interest,
            UserRef owner,
            ClientType clientType,
            BigDecimal estimatedValue,
            Instant customerSince,
            BigDecimal wonValue,
            Instant lastContactAt,
            long daysWithoutContact,
            NextTask nextTask,
            long pendingTasks,
            long overdueTasks
    ) {
    }

    public record UpcomingTask(UUID id, String title, FollowUpKind kind, Instant dueAt, boolean overdue, LeadRef lead,
                               UserRef assignee) {
    }

    /**
     * Indicadores de retenção e alertas de prazo.
     *
     * @param withoutContact clientes sem contato há mais de {@code inactiveDays} dias.
     * @param dueSoonTasks   tarefas pendentes de clientes que vencem nos próximos {@code dueSoonDays} dias.
     * @param upcoming       próximas tarefas (atrasadas primeiro), até 10.
     */
    public record RetentionSummary(
            long totalCustomers,
            long withoutContact,
            int inactiveDays,
            long overdueTasks,
            long dueSoonTasks,
            int dueSoonDays,
            List<UpcomingTask> upcoming
    ) {
    }
}
