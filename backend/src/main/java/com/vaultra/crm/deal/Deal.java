package com.vaultra.crm.deal;

import com.vaultra.crm.common.domain.TenantScopedEntity;
import com.vaultra.crm.lead.Lead;
import com.vaultra.crm.pipeline.PipelineStage;
import com.vaultra.crm.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Oportunidade de venda vinculada a um lead e posicionada em uma etapa do funil.
 */
@Entity
@Table(name = "deals")
public class Deal extends TenantScopedEntity {

    @Column(nullable = false, length = 160)
    private String title;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal value = BigDecimal.ZERO;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lead_id", nullable = false)
    private Lead lead;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stage_id", nullable = false)
    private PipelineStage stage;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id")
    private User owner;

    @Column(name = "expected_close_date")
    private LocalDate expectedCloseDate;

    @Column(name = "closed_at")
    private Instant closedAt;

    protected Deal() {
    }

    public Deal(UUID tenantId, String title, Lead lead, PipelineStage stage) {
        super(tenantId);
        this.title = title;
        this.lead = lead;
        moveTo(stage);
    }

    /** Ao entrar em etapa de fechamento (ganho/perdido) registra a data; ao reabrir, limpa. */
    public void moveTo(PipelineStage target) {
        this.stage = target;
        if (target.isClosed()) {
            if (closedAt == null) {
                closedAt = Instant.now();
            }
        } else {
            closedAt = null;
        }
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public BigDecimal getValue() {
        return value;
    }

    public void setValue(BigDecimal value) {
        this.value = value == null ? BigDecimal.ZERO : value;
    }

    public Lead getLead() {
        return lead;
    }

    public void setLead(Lead lead) {
        this.lead = lead;
    }

    public PipelineStage getStage() {
        return stage;
    }

    public User getOwner() {
        return owner;
    }

    public void setOwner(User owner) {
        this.owner = owner;
    }

    public LocalDate getExpectedCloseDate() {
        return expectedCloseDate;
    }

    public void setExpectedCloseDate(LocalDate expectedCloseDate) {
        this.expectedCloseDate = expectedCloseDate;
    }

    public Instant getClosedAt() {
        return closedAt;
    }
}
