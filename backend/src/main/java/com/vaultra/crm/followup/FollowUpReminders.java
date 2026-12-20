package com.vaultra.crm.followup;

import com.vaultra.crm.notification.NotificationContent;
import com.vaultra.crm.notification.NotificationService;
import com.vaultra.crm.notification.NotificationType;
import com.vaultra.crm.realtime.RealtimeEvent;
import com.vaultra.crm.security.TenantScope;
import com.vaultra.crm.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Avisa o responsável quando chega a hora marcada na tarefa.
 * <p>
 * O relógio roda a cada 30 s, mas só consulta o banco quando a próxima tarefa vence ou quando alguma muda. Consultar
 * sempre impediria o compute do Neon de suspender (ver arquitetura, seção 8). A próxima hora fica em memória, então,
 * como o {@code RealtimeHub}, isto supõe uma única instância da API.
 */
@Component
public class FollowUpReminders {

    private static final Logger log = LoggerFactory.getLogger(FollowUpReminders.class);
    private static final Instant NOW_OR_PAST = Instant.EPOCH;
    private static final Instant NEVER = Instant.MAX;
    private static final Duration RETRY_DELAY = Duration.ofMinutes(5);

    private final JdbcClient jdbc;
    private final TenantScope tenantScope;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final TransactionTemplate transactionTemplate;

    private final AtomicReference<Instant> nextCheck = new AtomicReference<>(NOW_OR_PAST);

    public FollowUpReminders(JdbcClient jdbc, TenantScope tenantScope, UserRepository userRepository,
                             NotificationService notificationService, TransactionTemplate transactionTemplate) {
        this.jdbc = jdbc;
        this.tenantScope = tenantScope;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.transactionTemplate = transactionTemplate;
    }

    /** Tarefa criada, reagendada, reaberta: a próxima hora guardada pode ter mudado. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onFollowUpChanged(RealtimeEvent event) {
        if (RealtimeEvent.FOLLOW_UP_UPDATED.equals(event.name())) {
            nextCheck.set(NOW_OR_PAST);
        }
    }

    @Scheduled(fixedDelay = 30_000)
    public void checkWhenDue() {
        if (!Instant.now().isBefore(nextCheck.get())) {
            remindDue();
        }
    }

    /** Avisa tudo o que já venceu e ainda não foi avisado, e guarda quando olhar de novo. */
    public void remindDue() {
        // Uma mudança durante o processamento volta o valor para NOW_OR_PAST, e o mínimo no fim a preserva.
        nextCheck.set(NEVER);
        Instant now = Instant.now();
        Instant next = now.plus(RETRY_DELAY);
        try {
            if (remindTenants(now)) {
                next = nextDueAfter(now);
            }
        } catch (RuntimeException e) {
            log.error("Falha ao verificar tarefas no prazo; nova tentativa em {}", RETRY_DELAY, e);
        }
        nextCheck.accumulateAndGet(next, (current, candidate) -> candidate.isBefore(current) ? candidate : current);
    }

    /** @return {@code false} se alguma empresa falhou. Cada uma tem a própria transação, e as outras seguem. */
    private boolean remindTenants(Instant now) {
        boolean succeeded = true;
        List<UUID> tenants = jdbc.sql("select app_tenants_with_due_follow_ups(:now)")
                .param("now", Timestamp.from(now)).query(UUID.class).list();
        for (UUID tenantId : tenants) {
            try {
                transactionTemplate.executeWithoutResult(status -> remindTenant(tenantId, now));
            } catch (RuntimeException e) {
                succeeded = false;
                log.error("Falha ao avisar as tarefas no prazo da empresa {}", tenantId, e);
            }
        }
        return succeeded;
    }

    /** O UPDATE marca e devolve as tarefas no mesmo comando: duas execuções simultâneas não avisam em dobro. */
    private void remindTenant(UUID tenantId, Instant now) {
        tenantScope.bind(tenantId);
        List<DueFollowUp> due = jdbc.sql("""
                        with due as (
                            update follow_ups set reminded_due_at = due_at
                            where tenant_id = :tenant and status = 'PENDING' and due_at <= :now
                              and reminded_due_at is distinct from due_at
                            returning id, title, due_at, assignee_id, lead_id
                        )
                        select due.id, due.title, due.due_at, due.assignee_id, due.lead_id, l.name as lead_name
                        from due
                        left join leads l on l.id = due.lead_id and l.tenant_id = :tenant
                        order by due.due_at
                        """)
                .param("tenant", tenantId)
                .param("now", Timestamp.from(now))
                .query((rs, rowNum) -> new DueFollowUp(rs.getObject("id", UUID.class), rs.getString("title"),
                        rs.getTimestamp("due_at").toInstant(), rs.getObject("assignee_id", UUID.class),
                        rs.getObject("lead_id", UUID.class), rs.getString("lead_name")))
                .list();
        for (DueFollowUp task : due) {
            notificationService.notifyOwner(tenantId,
                    userRepository.findByIdAndTenantId(task.assigneeId(), tenantId).orElse(null), null,
                    NotificationContent.of(NotificationType.FOLLOW_UP_DUE, task.title(), task.leadName())
                            .withFollowUp(task.id(), task.dueAt())
                            .withLead(task.leadId()));
        }
    }

    private Instant nextDueAfter(Instant now) {
        Timestamp next = jdbc.sql("select app_next_follow_up_due(:now)").param("now", Timestamp.from(now))
                .query(Timestamp.class).list().getFirst();
        return next == null ? NEVER : next.toInstant();
    }

    private record DueFollowUp(UUID id, String title, Instant dueAt, UUID assigneeId, UUID leadId, String leadName) {
    }
}
