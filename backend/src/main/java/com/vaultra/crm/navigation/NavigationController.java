package com.vaultra.crm.navigation;

import com.vaultra.crm.followup.FollowUpService;
import com.vaultra.crm.messaging.ConversationService;
import com.vaultra.crm.security.AuthenticatedUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Dados do menu lateral, presente em todas as telas. */
@RestController
@RequestMapping("/api/navigation")
public class NavigationController {

    private final FollowUpService followUpService;
    private final ConversationService conversationService;

    public NavigationController(FollowUpService followUpService, ConversationService conversationService) {
        this.followUpService = followUpService;
        this.conversationService = conversationService;
    }

    /** Contadores exibidos ao lado de Follow-ups e Atendimento. */
    @GetMapping("/counts")
    public NavigationCounts counts(AuthenticatedUser user) {
        return new NavigationCounts(followUpService.countOverdue(user), conversationService.countUnread(user));
    }

    /**
     * @param overdueFollowUps    tarefas pendentes com prazo vencido que o usuário vê na tela de follow-ups
     * @param unreadConversations conversas com mensagem não lida (e não o total de mensagens)
     */
    public record NavigationCounts(long overdueFollowUps, long unreadConversations) {
    }
}
