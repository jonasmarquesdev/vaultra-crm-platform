package com.vaultra.crm.interaction;

/** Tipo de interação no histórico. Todos são registrados pela equipe, menos {@link #WEBSITE}. */
public enum InteractionType {
    MEETING,
    CALL,
    /** Conversa no WhatsApp fora do CRM (ex.: celular pessoal). As do CRM entram sozinhas na linha do tempo. */
    WHATSAPP,
    EMAIL,
    NOTE,
    /** Atendimento/suporte pós-venda. */
    SUPPORT,
    /** Envio do formulário do site, sem autor: quem escreveu foi o lead. Não pode ser registrado à mão. */
    WEBSITE
}
