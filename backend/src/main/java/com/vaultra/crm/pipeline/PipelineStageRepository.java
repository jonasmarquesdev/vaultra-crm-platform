package com.vaultra.crm.pipeline;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PipelineStageRepository extends JpaRepository<PipelineStage, UUID> {

    List<PipelineStage> findAllByTenantIdOrderByPositionAsc(UUID tenantId);

    Optional<PipelineStage> findByIdAndTenantId(UUID id, UUID tenantId);

    Optional<PipelineStage> findFirstByTenantIdAndTypeOrderByPositionAsc(UUID tenantId, StageType type);
}
