package com.vaultra.crm.lead;

/**
 * O responsável por um lead que já existia mudou. Tratado na mesma transação: o atendimento passa as conversas do lead
 * para a mesma pessoa.
 */
public record LeadOwnerChanged(Lead lead) {
}
