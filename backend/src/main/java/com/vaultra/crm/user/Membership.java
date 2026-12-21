package com.vaultra.crm.user;

import com.vaultra.crm.common.domain.TenantScopedEntity;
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
 * Participação de uma pessoa na equipe de uma empresa. A mesma pessoa pode ter um vínculo em cada empresa, com perfil e
 * situação próprios, e cada vínculo ativo ocupa um assento.
 */
@Entity
@Table(name = "memberships")
public class Membership extends TenantScopedEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    /** Remover alguém da equipe desativa o vínculo; a pessoa e o histórico dela continuam. */
    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    protected Membership() {
    }

    public Membership(UUID tenantId, User user, Role role) {
        super(tenantId);
        this.user = user;
        this.role = role;
    }

    /** Entrada na empresa, por login ou troca. O próximo login abre a mais recente. */
    public void registerLogin() {
        this.lastLoginAt = Instant.now();
    }

    public User getUser() {
        return user;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Instant getLastLoginAt() {
        return lastLoginAt;
    }
}
