package com.vaultra.crm.notification;

public enum NotificationType {
    /** Lead que chegou sozinho, pelo WhatsApp (com a conversa) ou pelo formulário do site (sem ela). */
    LEAD_CREATED,
    /** Quem já é lead enviou o formulário do site. */
    LEAD_RETURNED,
    /** Outra pessoa definiu o destinatário como responsável pelo lead. */
    LEAD_ASSIGNED,
    /** Chegou a hora marcada na tarefa. */
    FOLLOW_UP_DUE,
    /** Primeira mensagem de um contato que já era lead. */
    CONVERSATION_STARTED,
    /** Um administrador passou a conversa para o destinatário. */
    CONVERSATION_ASSIGNED,
    MESSAGE_FAILED,
    /** Só para administradores. */
    DEAL_WON,
    /** Cobrança da assinatura recusada. Só para administradores. */
    PAYMENT_FAILED,
    /** A pessoa saiu da equipe sozinha; desativada por um administrador, não avisa. Só para administradores. */
    MEMBER_LEFT
}
