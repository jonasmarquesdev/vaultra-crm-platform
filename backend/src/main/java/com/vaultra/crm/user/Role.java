package com.vaultra.crm.user;

/**
 * Perfis de acesso dentro de uma empresa.
 */
public enum Role {
    /** Gestão da equipe, assinatura, configurações e visão geral de todos os dados da empresa. */
    ADMIN_EMPRESA,
    /** Gerencia os próprios leads, oportunidades e follow-ups. */
    VENDEDOR,
    /** Atende conversas do WhatsApp e gerencia os próprios leads e follow-ups. */
    ATENDENTE
}
