package com.vaultra.crm.pipeline;

import com.vaultra.crm.common.exception.BusinessException;
import com.vaultra.crm.common.exception.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class PipelineService {

    private final PipelineStageRepository stageRepository;

    public PipelineService(PipelineStageRepository stageRepository) {
        this.stageRepository = stageRepository;
    }

    /** Funil padrão do MVP: Novo Lead → Contato Feito → Proposta/Diagnóstico → Fechado Ganho / Perdido. */
    @Transactional
    public void createDefaultStages(UUID tenantId) {
        stageRepository.saveAll(List.of(
                new PipelineStage(tenantId, "Novo Lead", 0, StageType.OPEN),
                new PipelineStage(tenantId, "Contato Feito", 1, StageType.OPEN),
                new PipelineStage(tenantId, "Proposta/Diagnóstico", 2, StageType.OPEN),
                new PipelineStage(tenantId, "Fechado Ganho", 3, StageType.WON),
                new PipelineStage(tenantId, "Fechado Perdido", 4, StageType.LOST)));
    }

    @Transactional(readOnly = true)
    public List<PipelineStage> list(UUID tenantId) {
        return stageRepository.findAllByTenantIdOrderByPositionAsc(tenantId);
    }

    @Transactional(readOnly = true)
    public PipelineStage get(UUID tenantId, UUID stageId) {
        return stageRepository.findByIdAndTenantId(stageId, tenantId)
                .orElseThrow(() -> new NotFoundException("Etapa do funil"));
    }

    @Transactional(readOnly = true)
    public PipelineStage firstOpenStage(UUID tenantId) {
        return stageRepository.findFirstByTenantIdAndTypeOrderByPositionAsc(tenantId, StageType.OPEN)
                .orElseThrow(() -> new BusinessException("PIPELINE_NOT_CONFIGURED", "O funil não possui etapas abertas"));
    }
}
