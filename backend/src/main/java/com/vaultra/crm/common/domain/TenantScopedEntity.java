package com.vaultra.crm.common.domain;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;

import java.util.Objects;
import java.util.UUID;

/**
 * Base de toda entidade pertencente a uma empresa. O {@code tenant_id} é definido na criação e nunca muda;
 * os repositórios sempre filtram por ele (ver {@code findByIdAndTenantId} nos repositórios de cada módulo).
 */
@MappedSuperclass
public abstract class TenantScopedEntity extends BaseEntity {

    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;

    protected TenantScopedEntity() {
    }

    protected TenantScopedEntity(UUID tenantId) {
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
    }

    public UUID getTenantId() {
        return tenantId;
    }
}
