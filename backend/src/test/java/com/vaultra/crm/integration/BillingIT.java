package com.vaultra.crm.integration;

import com.vaultra.crm.integration.support.Api.Response;
import com.vaultra.crm.integration.support.IntegrationTest;
import com.vaultra.crm.integration.support.Session;
import com.vaultra.crm.user.Role;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class BillingIT extends IntegrationTest {

    @Test
    void empresaSemAssinaturaRecebe402ForaDosEndpointsDeCobranca() {
        Session admin = registerTenant();

        Response leads = api.get("/api/leads", admin.accessToken());
        assertThat(leads.status()).isEqualTo(402);
        assertThat(leads.text("code")).isEqualTo("SUBSCRIPTION_INACTIVE");
        assertThat(leads.text("subscriptionStatus")).isEqualTo("INCOMPLETE");

        Response subscription = api.get("/api/billing/subscription", admin.accessToken());
        assertThat(subscription.status()).isEqualTo(200);
        assertThat(subscription.text("status")).isEqualTo("INCOMPLETE");
        assertThat(subscription.body().path("seatsUsed").asLong()).isEqualTo(1);
        assertThat(api.get("/api/auth/me", admin.accessToken()).status()).isEqualTo(200);
    }

    @Test
    void checkoutSemStripeConfiguradoRetorna503() {
        Session admin = registerTenant();

        Response response = api.post("/api/billing/checkout", null, admin.accessToken());

        assertThat(response.status()).isEqualTo(503);
        assertThat(response.text("code")).isEqualTo("STRIPE_NOT_CONFIGURED");
    }

    @Test
    void webhookDeAssinaturaAtivaEmpresaEDefineAssentos() {
        Session admin = registerTenant();
        String customerId = linkStripeCustomer(admin.tenantId());

        Response webhook = sendStripeEvent("customer.subscription.updated",
                subscription(uniqueId("sub_"), customerId, "active", 5));

        assertThat(webhook.status()).isEqualTo(200);
        Response subscription = api.get("/api/billing/subscription", admin.accessToken());
        assertThat(subscription.text("status")).isEqualTo("ACTIVE");
        assertThat(subscription.body().path("seatLimit").asInt()).isEqualTo(5);
        assertThat(subscription.text("currentPeriodEnd")).isEqualTo("2027-01-01T00:00:00Z");
        assertThat(api.get("/api/leads", admin.accessToken()).status()).isEqualTo(200);
    }

    @Test
    void webhookComAssinaturaInvalidaRetorna400() {
        String payload = "{\"id\":\"evt_x\",\"object\":\"event\",\"type\":\"invoice.paid\",\"data\":{\"object\":{}}}";

        Response response = api.postRaw("/api/webhooks/stripe", payload, Map.of(
                "Content-Type", "application/json",
                "Stripe-Signature", "t=1700000000,v1=00ff"));

        assertThat(response.status()).isEqualTo(400);
    }

    @Test
    void eventoRepetidoEhProcessadoUmaUnicaVez() {
        Session admin = registerTenant();
        String customerId = linkStripeCustomer(admin.tenantId());
        String eventId = uniqueId("evt_");
        String payload = stripeEventPayload(eventId, "customer.subscription.updated",
                subscription(uniqueId("sub_"), customerId, "active", 4));

        assertThat(sendStripePayload(payload).status()).isEqualTo(200);
        setSubscription(admin.tenantId(), "CANCELED", 4);
        assertThat(sendStripePayload(payload).status()).isEqualTo(200);

        assertThat(jdbc.sql("select count(*) from stripe_events where id = :id").param("id", eventId)
                .query(Long.class).single()).isEqualTo(1);
        // A segunda entrega não reaplicou o evento (o status alterado manualmente foi mantido).
        assertThat(api.get("/api/billing/subscription", admin.accessToken()).text("status")).isEqualTo("CANCELED");
    }

    @Test
    void falhaDePagamentoMantemAcessoEPagamentoReativa() {
        Session admin = registerTenant();
        String customerId = linkStripeCustomer(admin.tenantId());
        sendStripeEvent("customer.subscription.updated", subscription(uniqueId("sub_"), customerId, "active", 3));

        sendStripeEvent("invoice.payment_failed", invoice(customerId));
        assertThat(api.get("/api/billing/subscription", admin.accessToken()).text("status")).isEqualTo("PAST_DUE");
        assertThat(api.get("/api/leads", admin.accessToken()).status()).isEqualTo(200);

        sendStripeEvent("invoice.paid", invoice(customerId));
        assertThat(api.get("/api/billing/subscription", admin.accessToken()).text("status")).isEqualTo("ACTIVE");
    }

    @Test
    void cancelamentoBloqueiaAcesso() {
        Session admin = registerTenant();
        String customerId = linkStripeCustomer(admin.tenantId());
        String subscriptionId = uniqueId("sub_");
        sendStripeEvent("customer.subscription.updated", subscription(subscriptionId, customerId, "active", 3));

        sendStripeEvent("customer.subscription.deleted", subscription(subscriptionId, customerId, "canceled", 3));

        Response leads = api.get("/api/leads", admin.accessToken());
        assertThat(leads.status()).isEqualTo(402);
        assertThat(leads.text("subscriptionStatus")).isEqualTo("CANCELED");
    }

    @Test
    void limiteDeAssentosImpedeNovosUsuarios() {
        Session admin = registerTenant();
        setSubscription(admin.tenantId(), "ACTIVE", 2);
        Session seller = createMember(admin, Role.VENDEDOR);

        Response blocked = api.post("/api/team", Map.of("name", "Extra", "email", uniqueEmail("extra"),
                "password", PASSWORD, "role", "ATENDENTE"), admin.accessToken());
        assertThat(blocked.status()).isEqualTo(422);
        assertThat(blocked.text("code")).isEqualTo("SEAT_LIMIT_REACHED");

        api.patch("/api/team/" + seller.userId(), Map.of("active", false), admin.accessToken());
        Response afterFreeingSeat = api.post("/api/team", Map.of("name", "Extra", "email", uniqueEmail("extra"),
                "password", PASSWORD, "role", "ATENDENTE"), admin.accessToken());
        assertThat(afterFreeingSeat.status()).isEqualTo(201);
    }

    private String linkStripeCustomer(UUID tenantId) {
        String customerId = uniqueId("cus_");
        jdbc.sql("update tenants set stripe_customer_id = :customer where id = :id")
                .param("customer", customerId)
                .param("id", tenantId)
                .update();
        return customerId;
    }

    private static Map<String, Object> subscription(String id, String customerId, String status, int seats) {
        return Map.of(
                "id", id, "object", "subscription", "customer", customerId, "status", status,
                "items", Map.of("object", "list", "data", List.of(Map.of(
                        "id", "si_" + id, "object", "subscription_item", "quantity", seats,
                        "current_period_end", 1798761600L))));
    }

    private static Map<String, Object> invoice(String customerId) {
        return Map.of("id", uniqueId("in_"), "object", "invoice", "customer", customerId);
    }
}
