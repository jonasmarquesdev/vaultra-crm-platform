package com.vaultra.crm.catalog;

import com.vaultra.crm.common.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.util.UUID;

/**
 * Item do catálogo de interesses/serviços da empresa (ex.: "Previdência privada", "BPO financeiro").
 * Não é excluído, só desativado: leads antigos continuam apontando para ele.
 */
@Entity
@Table(name = "catalog_items")
public class CatalogItem extends TenantScopedEntity {

    @Column(nullable = false, length = 80)
    private String name;

    @Column(nullable = false)
    private int position;

    @Column(nullable = false)
    private boolean active = true;

    protected CatalogItem() {
    }

    public CatalogItem(UUID tenantId, String name, int position) {
        super(tenantId);
        this.name = name;
        this.position = position;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getPosition() {
        return position;
    }

    public void setPosition(int position) {
        this.position = position;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
