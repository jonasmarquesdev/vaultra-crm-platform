package com.vaultra.crm.interaction;

import com.vaultra.crm.common.domain.TenantScopedEntity;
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
import java.util.UUID;

/**
 * Registro no histórico de relacionamento de um lead/cliente (reunião, ligação, nota, atendimento...).
 */
@Entity
@Table(name = "interactions")
public class Interaction extends TenantScopedEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lead_id", nullable = false)
    private Lead lead;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id")
    private User author;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private InteractionType type;

    @Column(nullable = false, columnDefinition = "text")
    private String summary;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected Interaction() {
    }

    public Interaction(UUID tenantId, Lead lead, User author, InteractionType type, String summary, Instant occurredAt) {
        super(tenantId);
        this.lead = lead;
        this.author = author;
        this.type = type;
        this.summary = summary;
        this.occurredAt = occurredAt;
    }

    public Lead getLead() {
        return lead;
    }

    public User getAuthor() {
        return author;
    }

    public InteractionType getType() {
        return type;
    }

    public String getSummary() {
        return summary;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }
}
