package com.vaultra.crm.interaction;

/** Tipo de interação registrada manualmente no histórico. */
public enum InteractionType {
    MEETING,
    CALL,
    /** Conversa no WhatsApp fora do CRM (ex.: celular pessoal). As do CRM entram sozinhas na linha do tempo. */
    WHATSAPP,
    EMAIL,
    NOTE,
    /** Atendimento/suporte pós-venda. */
    SUPPORT
}
