package com.vaultra.crm.pipeline;

import com.vaultra.crm.common.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.util.UUID;

/**
 * Etapa do funil de vendas. Cada empresa tem as próprias etapas, criadas com o padrão do MVP no cadastro.
 */
@Entity
@Table(name = "pipeline_stages")
public class PipelineStage extends TenantScopedEntity {

    @Column(nullable = false, length = 80)
    private String name;

    @Column(nullable = false)
    private int position;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private StageType type;

    protected PipelineStage() {
    }

    public PipelineStage(UUID tenantId, String name, int position, StageType type) {
        super(tenantId);
        this.name = name;
        this.position = position;
        this.type = type;
    }

    public String getName() {
        return name;
    }

    public int getPosition() {
        return position;
    }

    public StageType getType() {
        return type;
    }

    public boolean isClosed() {
        return type != StageType.OPEN;
    }
}
