package com.vaultra.crm.interaction;

import com.vaultra.crm.interaction.InteractionDtos.InteractionRequest;
import com.vaultra.crm.interaction.InteractionDtos.TimelineEntry;
import com.vaultra.crm.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Histórico de relacionamento de um lead/cliente. A visibilidade segue a do lead. */
@RestController
public class InteractionController {

    private final InteractionService interactionService;

    public InteractionController(InteractionService interactionService) {
        this.interactionService = interactionService;
    }

    /** Linha do tempo: interações registradas + mensagens do WhatsApp, mais recentes primeiro. */
    @GetMapping("/api/leads/{leadId}/timeline")
    public List<TimelineEntry> timeline(AuthenticatedUser user, @PathVariable UUID leadId,
                                        @RequestParam(defaultValue = "50") int limit) {
        return interactionService.timeline(user, leadId, limit);
    }

    @PostMapping("/api/leads/{leadId}/interactions")
    @ResponseStatus(HttpStatus.CREATED)
    public TimelineEntry create(AuthenticatedUser user, @PathVariable UUID leadId,
                                @Valid @RequestBody InteractionRequest request) {
        return interactionService.create(user, leadId, request);
    }

    @DeleteMapping("/api/interactions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(AuthenticatedUser user, @PathVariable UUID id) {
        interactionService.delete(user, id);
    }
}
