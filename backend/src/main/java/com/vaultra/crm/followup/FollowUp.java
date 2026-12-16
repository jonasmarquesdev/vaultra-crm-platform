package com.vaultra.crm.followup;

import com.vaultra.crm.common.domain.TenantScopedEntity;
import com.vaultra.crm.deal.Deal;
import com.vaultra.crm.lead.Lead;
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
import java.time.ZoneId;
import java.util.UUID;

/**
 * Tarefa/lembrete com data e hora, vinculada a um lead e/ou oportunidade. No pós-venda vira acompanhamento
 * (revisão, renovação, check-in) e pode se repetir.
 */
@Entity
@Table(name = "follow_ups")
public class FollowUp extends TenantScopedEntity {

    @Column(nullable = false, length = 160)
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @Column(name = "due_at", nullable = false)
    private Instant dueAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private FollowUpStatus status = FollowUpStatus.PENDING;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private FollowUpKind kind = FollowUpKind.FOLLOW_UP;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private Recurrence recurrence = Recurrence.NONE;

    /** Ocorrência anterior, quando esta foi gerada pela conclusão de uma tarefa recorrente. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "previous_id")
    private FollowUp previous;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assignee_id", nullable = false)
    private User assignee;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lead_id")
    private Lead lead;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "deal_id")
    private Deal deal;

    protected FollowUp() {
    }

    public FollowUp(UUID tenantId, String title, Instant dueAt, User assignee) {
        super(tenantId);
        this.title = title;
        this.dueAt = dueAt;
        this.assignee = assignee;
    }

    public void complete() {
        status = FollowUpStatus.DONE;
        completedAt = Instant.now();
    }

    public void reopen() {
        status = FollowUpStatus.PENDING;
        completedAt = null;
    }

    /** Próxima ocorrência de uma tarefa recorrente: mesmos dados, novo vencimento, pendente. */
    public FollowUp nextOccurrence(Instant now, ZoneId zone) {
        FollowUp next = new FollowUp(getTenantId(), title, recurrence.next(dueAt, now, zone), assignee);
        next.description = description;
        next.kind = kind;
        next.recurrence = recurrence;
        next.lead = lead;
        next.deal = deal;
        next.previous = this;
        return next;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Instant getDueAt() {
        return dueAt;
    }

    public void setDueAt(Instant dueAt) {
        this.dueAt = dueAt;
    }

    public FollowUpStatus getStatus() {
        return status;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public User getAssignee() {
        return assignee;
    }

    public void setAssignee(User assignee) {
        this.assignee = assignee;
    }

    public Lead getLead() {
        return lead;
    }

    public void setLead(Lead lead) {
        this.lead = lead;
    }

    public Deal getDeal() {
        return deal;
    }

    public void setDeal(Deal deal) {
        this.deal = deal;
    }

    public FollowUpKind getKind() {
        return kind;
    }

    public void setKind(FollowUpKind kind) {
        this.kind = kind == null ? FollowUpKind.FOLLOW_UP : kind;
    }

    public Recurrence getRecurrence() {
        return recurrence;
    }

    public void setRecurrence(Recurrence recurrence) {
        this.recurrence = recurrence == null ? Recurrence.NONE : recurrence;
    }
}
