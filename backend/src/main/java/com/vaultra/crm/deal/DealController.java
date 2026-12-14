package com.vaultra.crm.deal;

import com.vaultra.crm.deal.DealDtos.DealRequest;
import com.vaultra.crm.deal.DealDtos.DealResponse;
import com.vaultra.crm.deal.DealDtos.MoveStageRequest;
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
@RequestMapping("/api/deals")
public class DealController {

    private final DealService dealService;

    public DealController(DealService dealService) {
        this.dealService = dealService;
    }

    @GetMapping
    public List<DealResponse> board(AuthenticatedUser user,
                                    @RequestParam(required = false) UUID ownerId,
                                    @RequestParam(required = false) UUID leadId) {
        return dealService.board(user, ownerId, leadId);
    }

    @GetMapping("/{id}")
    public DealResponse get(AuthenticatedUser user, @PathVariable UUID id) {
        return dealService.get(user, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DealResponse create(AuthenticatedUser user, @Valid @RequestBody DealRequest request) {
        return dealService.create(user, request);
    }

    @PutMapping("/{id}")
    public DealResponse update(AuthenticatedUser user, @PathVariable UUID id, @Valid @RequestBody DealRequest request) {
        return dealService.update(user, id, request);
    }

    @PatchMapping("/{id}/stage")
    public DealResponse move(AuthenticatedUser user, @PathVariable UUID id, @Valid @RequestBody MoveStageRequest request) {
        return dealService.moveToStage(user, id, request.stageId());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(AuthenticatedUser user, @PathVariable UUID id) {
        dealService.delete(user, id);
    }
}
