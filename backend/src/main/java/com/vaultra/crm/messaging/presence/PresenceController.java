package com.vaultra.crm.messaging.presence;

import com.vaultra.crm.messaging.presence.PresenceDtos.ConversationViewers;
import com.vaultra.crm.messaging.presence.PresenceDtos.PresenceRequest;
import com.vaultra.crm.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Presença na conversa: quem está com ela aberta e quem está digitando. */
@RestController
@RequestMapping("/api/conversations/{conversationId}/presence")
public class PresenceController {

    private final PresenceService presenceService;

    public PresenceController(PresenceService presenceService) {
        this.presenceService = presenceService;
    }

    /** Abre a conversa nesta aba ou renova o aviso. Devolve quem está nela, incluindo quem pergunta. */
    @PutMapping
    public ConversationViewers enter(AuthenticatedUser user, @PathVariable UUID conversationId,
                                     @Valid @RequestBody PresenceRequest request) {
        return presenceService.enter(user, conversationId, request.tabId(), request.typing());
    }

    @DeleteMapping("/{tabId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void leave(AuthenticatedUser user, @PathVariable UUID conversationId, @PathVariable String tabId) {
        presenceService.leave(user, conversationId, tabId);
    }
}
