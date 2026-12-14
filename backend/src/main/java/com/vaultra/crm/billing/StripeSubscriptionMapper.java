package com.vaultra.crm.billing;

import com.vaultra.crm.tenant.SubscriptionStatus;

/**
 * Traduz o status de assinatura do Stripe para o status interno da empresa.
 */
public final class StripeSubscriptionMapper {

    private StripeSubscriptionMapper() {
    }

    public static SubscriptionStatus toStatus(String stripeStatus) {
        return switch (stripeStatus == null ? "" : stripeStatus) {
            case "active", "trialing" -> SubscriptionStatus.ACTIVE;
            case "past_due", "unpaid" -> SubscriptionStatus.PAST_DUE;
            case "canceled", "incomplete_expired" -> SubscriptionStatus.CANCELED;
            default -> SubscriptionStatus.INCOMPLETE; // incomplete, paused
        };
    }
}
