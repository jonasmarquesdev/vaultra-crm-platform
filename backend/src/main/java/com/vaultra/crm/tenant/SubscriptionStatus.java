package com.vaultra.crm.tenant;

/**
 * Situação da assinatura da empresa, derivada dos eventos do Stripe.
 */
public enum SubscriptionStatus {
    /** Empresa criada, aguardando a conclusão do primeiro Checkout. */
    INCOMPLETE,
    ACTIVE,
    /** Pagamento falhou; o acesso continua liberado durante as novas tentativas de cobrança do Stripe. */
    PAST_DUE,
    CANCELED;

    public boolean grantsAccess() {
        return this == ACTIVE || this == PAST_DUE;
    }
}
