package com.vaultra.crm.pipeline;

import com.vaultra.crm.security.AuthenticatedUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/pipeline")
public class PipelineController {

    private final PipelineService pipelineService;

    public PipelineController(PipelineService pipelineService) {
        this.pipelineService = pipelineService;
    }

    @GetMapping("/stages")
    public List<StageResponse> stages(AuthenticatedUser user) {
        return pipelineService.list(user.tenantId()).stream().map(StageResponse::of).toList();
    }

    public record StageResponse(UUID id, String name, int position, StageType type) {

        static StageResponse of(PipelineStage stage) {
            return new StageResponse(stage.getId(), stage.getName(), stage.getPosition(), stage.getType());
        }
    }
}
