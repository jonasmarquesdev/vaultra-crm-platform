package com.vaultra.crm.messaging;

import com.vaultra.crm.common.web.PageResponse;
import com.vaultra.crm.messaging.ConversationDtos.AssignConversationRequest;
import com.vaultra.crm.messaging.ConversationDtos.ConversationCounts;
import com.vaultra.crm.messaging.ConversationDtos.ConversationFilter;
import com.vaultra.crm.messaging.ConversationDtos.ConversationSummary;
import com.vaultra.crm.messaging.ConversationDtos.MessageResponse;
import com.vaultra.crm.messaging.ConversationDtos.SendMessageRequest;
import com.vaultra.crm.messaging.ConversationDtos.StartConversationRequest;
import com.vaultra.crm.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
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

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/conversations")
public class ConversationController {

    private final ConversationService conversationService;

    public ConversationController(ConversationService conversationService) {
        this.conversationService = conversationService;
    }

    /** Exemplo: {@code GET /api/conversations?filter=MINE&search=ana}. */
    @GetMapping
    public PageResponse<ConversationSummary> inbox(AuthenticatedUser user,
                                                   @RequestParam(defaultValue = "ALL") ConversationFilter filter,
                                                   @RequestParam(required = false) String search,
                                                   @PageableDefault(size = 30) Pageable pageable) {
        return conversationService.inbox(user, filter, search, pageable);
    }

    @GetMapping("/counts")
    public ConversationCounts counts(AuthenticatedUser user) {
        return conversationService.counts(user);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ConversationSummary start(AuthenticatedUser user, @Valid @RequestBody StartConversationRequest request) {
        return conversationService.startWithLead(user, request.leadId());
    }

    @GetMapping("/{id}")
    public ConversationSummary get(AuthenticatedUser user, @PathVariable UUID id) {
        return conversationService.get(user, id);
    }

    @GetMapping("/{id}/messages")
    public List<MessageResponse> messages(AuthenticatedUser user, @PathVariable UUID id,
                                          @RequestParam(required = false)
                                          @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant before,
                                          @RequestParam(defaultValue = "50") int limit) {
        return conversationService.history(user, id, before, limit);
    }

    @PostMapping("/{id}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse send(AuthenticatedUser user, @PathVariable UUID id,
                                @Valid @RequestBody SendMessageRequest request) {
        return conversationService.send(user, id, request);
    }

    @PutMapping("/{id}/assignee")
    @PreAuthorize("hasRole('ADMIN_EMPRESA')")
    public ConversationSummary assign(AuthenticatedUser user, @PathVariable UUID id,
                                      @Valid @RequestBody AssignConversationRequest request) {
        return conversationService.assign(user, id, request.assigneeId());
    }

    @PatchMapping("/{id}/close")
    public ConversationSummary close(AuthenticatedUser user, @PathVariable UUID id) {
        return conversationService.close(user, id);
    }

    @PatchMapping("/{id}/reopen")
    public ConversationSummary reopen(AuthenticatedUser user, @PathVariable UUID id) {
        return conversationService.reopen(user, id);
    }

    @PostMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAsRead(AuthenticatedUser user, @PathVariable UUID id) {
        conversationService.markAsRead(user, id);
    }
}
