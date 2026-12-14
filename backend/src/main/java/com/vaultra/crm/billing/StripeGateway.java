package com.vaultra.crm.billing;

import com.stripe.StripeClient;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.exception.StripeException;
import com.stripe.model.Customer;
import com.stripe.model.Event;
import com.stripe.model.Subscription;
import com.stripe.net.Webhook;
import com.stripe.param.CustomerCreateParams;
import com.stripe.param.checkout.SessionCreateParams;
import com.vaultra.crm.common.exception.BusinessException;
import com.vaultra.crm.config.AppProperties;
import com.vaultra.crm.tenant.Tenant;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Único ponto do código que conversa com a API do Stripe.
 */
@Component
public class StripeGateway {

    private final AppProperties.Stripe properties;
    private final StripeClient client;

    public StripeGateway(AppProperties properties) {
        this.properties = properties.stripe();
        this.client = isBlank(this.properties.secretKey()) ? null : new StripeClient(this.properties.secretKey());
    }

    public String createCustomer(Tenant tenant, String billingEmail) {
        CustomerCreateParams params = CustomerCreateParams.builder()
                .setName(tenant.getName())
                .setEmail(billingEmail)
                .putMetadata("tenant_id", tenant.getId().toString())
                .build();
        try {
            Customer customer = client().v1().customers().create(params);
            return customer.getId();
        } catch (StripeException e) {
            throw stripeFailure(e);
        }
    }

    /** Checkout de assinatura por assento: {@code quantity} = número de usuários contratados. */
    public String createCheckoutSession(Tenant tenant, long seats) {
        if (isBlank(properties.priceId())) {
            throw new BusinessException("STRIPE_NOT_CONFIGURED", "STRIPE_PRICE_ID não configurado",
                    HttpStatus.SERVICE_UNAVAILABLE);
        }
        SessionCreateParams params = SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.SUBSCRIPTION)
                .setCustomer(tenant.getStripeCustomerId())
                .setClientReferenceId(tenant.getId().toString())
                .addLineItem(SessionCreateParams.LineItem.builder()
                        .setPrice(properties.priceId())
                        .setQuantity(seats)
                        .build())
                .setSubscriptionData(SessionCreateParams.SubscriptionData.builder()
                        .putMetadata("tenant_id", tenant.getId().toString())
                        .build())
                .setAllowPromotionCodes(true)
                .setSuccessUrl(properties.successUrl())
                .setCancelUrl(properties.cancelUrl())
                .build();
        try {
            return client().v1().checkout().sessions().create(params).getUrl();
        } catch (StripeException e) {
            throw stripeFailure(e);
        }
    }

    /** Portal do cliente: trocar cartão, ver faturas, alterar assentos ou cancelar. */
    public String createPortalSession(String customerId) {
        com.stripe.param.billingportal.SessionCreateParams params =
                com.stripe.param.billingportal.SessionCreateParams.builder()
                        .setCustomer(customerId)
                        .setReturnUrl(properties.portalReturnUrl())
                        .build();
        try {
            return client().v1().billingPortal().sessions().create(params).getUrl();
        } catch (StripeException e) {
            throw stripeFailure(e);
        }
    }

    public Subscription retrieveSubscription(String subscriptionId) {
        try {
            return client().v1().subscriptions().retrieve(subscriptionId);
        } catch (StripeException e) {
            throw stripeFailure(e);
        }
    }

    /** Valida a assinatura {@code Stripe-Signature} e desserializa o evento. */
    public Event parseWebhook(String payload, String signatureHeader) throws SignatureVerificationException {
        if (isBlank(properties.webhookSecret())) {
            throw new IllegalStateException("STRIPE_WEBHOOK_SECRET não configurado");
        }
        return Webhook.constructEvent(payload, signatureHeader, properties.webhookSecret());
    }

    private StripeClient client() {
        if (client == null) {
            throw new BusinessException("STRIPE_NOT_CONFIGURED", "STRIPE_SECRET_KEY não configurada",
                    HttpStatus.SERVICE_UNAVAILABLE);
        }
        return client;
    }

    private static BusinessException stripeFailure(StripeException e) {
        return new BusinessException("STRIPE_ERROR", "Falha ao comunicar com o Stripe: " + e.getMessage(),
                HttpStatus.BAD_GATEWAY);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
