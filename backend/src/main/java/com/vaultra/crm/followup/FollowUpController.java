package com.vaultra.crm.followup;

import com.vaultra.crm.followup.FollowUpDtos.FollowUpFilter;
import com.vaultra.crm.followup.FollowUpDtos.FollowUpRequest;
import com.vaultra.crm.followup.FollowUpDtos.FollowUpResponse;
import com.vaultra.crm.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/follow-ups")
public class FollowUpController {

    private final FollowUpService followUpService;

    public FollowUpController(FollowUpService followUpService) {
        this.followUpService = followUpService;
    }

    /** Exemplo: {@code GET /api/follow-ups?filter=TODAY}. */
    @GetMapping
    public List<FollowUpResponse> list(AuthenticatedUser user,
                                       @RequestParam(defaultValue = "PENDING") FollowUpFilter filter,
                                       @RequestParam(required = false) UUID assigneeId,
                                       @RequestParam(required = false) UUID leadId) {
        return followUpService.list(user, filter, assigneeId, leadId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FollowUpResponse create(AuthenticatedUser user, @Valid @RequestBody FollowUpRequest request) {
        return followUpService.create(user, request);
    }

    @PutMapping("/{id}")
    public FollowUpResponse update(AuthenticatedUser user, @PathVariable UUID id,
                                   @Valid @RequestBody FollowUpRequest request) {
        return followUpService.update(user, id, request);
    }

    @PatchMapping("/{id}/complete")
    public FollowUpResponse complete(AuthenticatedUser user, @PathVariable UUID id) {
        return followUpService.complete(user, id);
    }

    @PatchMapping("/{id}/reopen")
    public FollowUpResponse reopen(AuthenticatedUser user, @PathVariable UUID id) {
        return followUpService.reopen(user, id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(AuthenticatedUser user, @PathVariable UUID id) {
        followUpService.delete(user, id);
    }
}
