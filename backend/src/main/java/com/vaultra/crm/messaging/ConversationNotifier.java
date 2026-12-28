package com.vaultra.crm.messaging;

import com.vaultra.crm.lead.Lead;
import com.vaultra.crm.notification.NotificationContent;
import com.vaultra.crm.notification.NotificationService;
import com.vaultra.crm.notification.NotificationType;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Notificações do atendimento. Vão para o responsável pela conversa ou, sem ele, para os administradores.
 */
@Component
public class ConversationNotifier {

    private final NotificationService notificationService;

    public ConversationNotifier(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    /**
     * Um contato escreveu pela primeira vez. Se ele também virou lead agora, sai só o aviso de lead novo, que já abre
     * a conversa: dois avisos pela mesma mensagem seriam ruído.
     */
    public void contactWrote(Conversation conversation, boolean leadCreated) {
        send(conversation, null, leadCreated ? NotificationType.LEAD_CREATED : NotificationType.CONVERSATION_STARTED,
                conversation.getLastMessagePreview());
    }

    /** @param actorId quem enviou, quando a falha volta na mesma hora (a tela já mostra o erro); senão, nulo */
    public void messageFailed(Message message, UUID actorId) {
        send(message.getConversation(), actorId, NotificationType.MESSAGE_FAILED, message.getBody());
    }

    /** @param actorId o administrador que passou a conversa; se ele a passou para si mesmo, não há aviso */
    public void assigned(Conversation conversation, UUID actorId) {
        send(conversation, actorId, NotificationType.CONVERSATION_ASSIGNED, conversation.getLastMessagePreview());
    }

    private void send(Conversation conversation, UUID actorId, NotificationType type, String detail) {
        Lead lead = conversation.getLead();
        NotificationContent content = NotificationContent.of(type, contactName(conversation, lead), detail)
                .withLead(lead == null ? null : lead.getId())
                .withConversation(conversation.getId());
        notificationService.notifyOwner(conversation.getTenantId(), conversation.getAssignee(), actorId, content);
    }

    private static String contactName(Conversation conversation, Lead lead) {
        if (lead != null) {
            return lead.getName();
        }
        return conversation.getContactName() != null ? conversation.getContactName() : "+" + conversation.getContactWaId();
    }
}
