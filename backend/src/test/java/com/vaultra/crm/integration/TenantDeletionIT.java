package com.vaultra.crm.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.vaultra.crm.integration.support.Api.Response;
import com.vaultra.crm.integration.support.IntegrationTest;
import com.vaultra.crm.integration.support.Session;
import com.vaultra.crm.tenant.TenantDeletionService;
import com.vaultra.crm.user.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/**
 * Exclusão de empresa: arquivar tira o acesso da equipe e libera o número de WhatsApp, os administradores ainda podem
 * restaurar, e a tarefa diária apaga os dados depois do prazo, só os daquela empresa.
 */
class TenantDeletionIT extends IntegrationTest {

    @Autowired
    private TenantDeletionService deletionService;

    // ---------------------------------------------------------------- excluir e restaurar

    @Test
    void empresaExcluidaSomeParaAEquipeEVoltaAoRestaurar() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        setSubscription(admin.tenantId(), "CANCELED", 3);

        Response deleted = delete(admin);

        assertThat(deleted.status()).as(deleted.toString()).isEqualTo(200);
        Instant purgeAt = Instant.parse(deleted.text("purgeAt"));
        assertThat(purgeAt).isCloseTo(Instant.now().plus(Duration.ofDays(30)), within(1, ChronoUnit.MINUTES));
        assertThat(refresh(seller).status()).isEqualTo(401);
        assertThat(requestLogin(seller).status()).isEqualTo(401);

        // O administrador continua entrando, para poder desistir. Excluir de novo não renova o prazo.
        Session again = login(admin.email());
        assertThat(again.tenantId()).isEqualTo(admin.tenantId());
        assertThat(refresh(admin).status()).isEqualTo(200);
        assertThat(me(again).path("tenant").path("purgeAt").asText()).isEqualTo(deleted.text("purgeAt"));
        assertThat(me(again).path("tenants").get(0).path("purgeAt").asText()).isEqualTo(deleted.text("purgeAt"));
        assertThat(delete(again).text("purgeAt")).isEqualTo(deleted.text("purgeAt"));

        assertThat(api.delete("/api/settings/company/deletion", again.accessToken()).status()).isEqualTo(204);
        assertThat(me(again).path("tenant").path("purgeAt").isNull()).isTrue();
        assertThat(requestLogin(seller).status()).isEqualTo(200);
    }

    @Test
    void exigeONomeDaEmpresaEAssinaturaEncerrada() {
        Session admin = registerActiveTenant();

        assertThat(delete(admin, "Outra empresa").text("code")).isEqualTo("COMPANY_NAME_MISMATCH");
        assertThat(delete(admin, " ").status()).isEqualTo(400);
        for (String status : List.of("ACTIVE", "PAST_DUE")) {
            setSubscription(admin.tenantId(), status, 3);
            Response refused = delete(admin);
            assertThat(refused.status()).as(status).isEqualTo(409);
            assertThat(refused.text("code")).isEqualTo("SUBSCRIPTION_ACTIVE");
        }
        assertThat(me(admin).path("tenant").path("purgeAt").isNull()).isTrue();

        setSubscription(admin.tenantId(), "CANCELED", 3);
        assertThat(delete(admin, "  " + companyName(admin).toUpperCase() + " ").status()).isEqualTo(200);
    }

    @Test
    void soQuemAindaEAdministradorExcluiERestaura() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        Session formerAdmin = createMember(admin, Role.ADMIN_EMPRESA);
        api.patch("/api/team/" + formerAdmin.userId(), Map.of("role", "VENDEDOR"), admin.accessToken());
        setSubscription(admin.tenantId(), "CANCELED", 3);

        assertThat(delete(seller).status()).isEqualTo(403);
        assertThat(delete(formerAdmin).status()).as("o access token ainda diz administrador").isEqualTo(403);

        assertThat(delete(admin).status()).isEqualTo(200);
        assertThat(api.delete("/api/settings/company/deletion", formerAdmin.accessToken()).status()).isEqualTo(403);
        assertThat(requestLogin(formerAdmin).status()).isEqualTo(401);
    }

    @Test
    void excluirLiberaONumeroDeWhatsAppEMantemAsConversas() {
        Session companyA = registerActiveTenant();
        Session companyB = registerActiveTenant();
        String phoneNumberId = uniqueId("pn");
        configureWhatsApp(companyA, phoneNumberId);
        receiveMessage(phoneNumberId);
        assertThat(configureWhatsApp(companyB, phoneNumberId).text("code")).isEqualTo("PHONE_NUMBER_IN_USE");

        setSubscription(companyA.tenantId(), "CANCELED", 3);
        delete(companyA);
        assertThat(configureWhatsApp(companyB, phoneNumberId).status()).isEqualTo(200);

        api.delete("/api/settings/company/deletion", companyA.accessToken());
        setSubscription(companyA.tenantId(), "ACTIVE", 3);
        assertThat(api.get("/api/settings/whatsapp", companyA.accessToken()).status()).as("sem número").isEqualTo(204);
        assertThat(api.get("/api/conversations", companyA.accessToken()).body().path("totalElements").asInt())
                .isEqualTo(1);
    }

    @Test
    void quemParticipaDeOutraEmpresaEntraNelaEVeAExcluidaSoSeForAdministrador() {
        Session inA = registerActiveTenant();
        Session companyB = registerActiveTenant();
        Session sellerOfA = createMember(inA, Role.VENDEDOR);
        for (Session person : List.of(inA, sellerOfA)) {
            api.post("/api/team", Map.of("name", "Ignorado", "email", person.email(), "password", PASSWORD,
                    "role", "VENDEDOR"), companyB.accessToken());
        }
        setSubscription(inA.tenantId(), "CANCELED", 3);
        delete(inA);

        // A empresa excluída foi a última usada pelos dois, e mesmo assim o login abre a outra.
        Session admin = login(inA.email());
        Session seller = login(sellerOfA.email());

        assertThat(admin.tenantId()).isEqualTo(companyB.tenantId());
        assertThat(seller.tenantId()).isEqualTo(companyB.tenantId());
        assertThat(me(admin).path("tenants")).hasSize(2);
        assertThat(me(seller).path("tenants")).hasSize(1);
        assertThat(requestSwitch(seller, inA.tenantId()).text("code")).isEqualTo("TENANT_UNAVAILABLE");
        assertThat(switchTo(admin, inA.tenantId()).tenantId()).isEqualTo(inA.tenantId());
    }

    @Test
    void empresaExcluidaNaoContaNoLimiteNemImpedeNovoCadastro() {
        Session admin = registerTenant();
        Session member = createMemberWithoutSubscription(admin);

        assertThat(delete(admin).status()).as("aguardando ativação também pode ser excluída").isEqualTo(200);

        Response created = api.post("/api/auth/create-tenant", Map.of("refreshToken", admin.refreshToken(),
                "companyName", "Recomeço"), null);
        assertThat(created.status()).as(created.toString()).isEqualTo(201);
        assertThat(register(member).status()).as("quem só participava dela abre a própria").isEqualTo(201);
    }

    @Test
    void assinaturaPagaDepoisDaExclusaoRestauraAEmpresa() {
        Session admin = registerTenant();
        String customerId = uniqueId("cus_");
        jdbc.sql("update tenants set stripe_customer_id = :customer where id = :id").param("customer", customerId)
                .param("id", admin.tenantId()).update();
        delete(admin);

        sendStripeEvent("customer.subscription.updated", Map.of("id", uniqueId("sub_"), "object", "subscription",
                "customer", customerId, "status", "active",
                "items", Map.of("object", "list", "data", List.of(Map.of("id", uniqueId("si_"), "object",
                        "subscription_item", "quantity", 3, "current_period_end", 1798761600L)))));

        JsonNode tenant = me(admin).path("tenant");
        assertThat(tenant.path("subscriptionStatus").asText()).isEqualTo("ACTIVE");
        assertThat(tenant.path("purgeAt").isNull()).isTrue();
    }

    // ---------------------------------------------------------------- apagar os dados

    @Test
    void depoisDoPrazoApagaTudoDaEmpresaESoDela() {
        Session expired = tenantWithDataInEveryTable();
        Session recent = tenantWithDataInEveryTable();
        Session inUse = tenantWithDataInEveryTable();
        assertThat(tablesWithDataOf(expired)).as("o cenário cobre todas as tabelas").isEqualTo(tenantTables());
        archiveInThePast(expired, Duration.ofDays(30).plusMinutes(1));
        archiveInThePast(recent, Duration.ofDays(30).minusMinutes(5));

        deletionService.purgeExpired();

        assertThat(tablesWithDataOf(expired)).isEmpty();
        assertThat(tenantExists(expired)).isFalse();
        assertThat(requestLogin(expired).status()).isEqualTo(401);
        for (Session kept : List.of(recent, inUse)) {
            assertThat(tenantExists(kept)).isTrue();
            assertThat(tablesWithDataOf(kept)).isEqualTo(tenantTables());
        }

        // A conta da pessoa fica, e serve para recomeçar.
        Response restarted = register(expired);
        assertThat(restarted.status()).as(restarted.toString()).isEqualTo(201);
        assertThat(restarted.body().path("user").path("id").asText()).isEqualTo(expired.userId().toString());
    }

    @Test
    void empresaComAssinaturaAtivaNuncaEApagada() {
        Session admin = registerActiveTenant();
        archiveInThePast(admin, Duration.ofDays(60));
        setSubscription(admin.tenantId(), "ACTIVE", 3);

        deletionService.purgeExpired();

        assertThat(tenantExists(admin)).isTrue();
    }

    // ---------------------------------------------------------------- apoio

    /** Empresa com pelo menos uma linha em cada tabela que tem {@code tenant_id}. */
    private Session tenantWithDataInEveryTable() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        String lead = api.post("/api/leads", Map.of("name", "Lead", "source", "OTHER", "ownerId", seller.userId()),
                admin.accessToken()).text("id");
        String deal = api.post("/api/deals", Map.of("title", "Negócio", "leadId", lead, "value", 100),
                admin.accessToken()).text("id");
        api.post("/api/follow-ups", Map.of("title", "Tarefa", "leadId", lead, "dealId", deal,
                "dueAt", Instant.now().plus(Duration.ofDays(1)).toString()), admin.accessToken());
        api.post("/api/leads/" + lead + "/interactions", Map.of("type", "NOTE", "summary", "Anotação"),
                admin.accessToken());
        String phoneNumberId = uniqueId("pn");
        configureWhatsApp(admin, phoneNumberId);
        receiveMessage(phoneNumberId);
        api.put("/api/settings/site-form", Map.of("domains", List.of("exemplo.com.br"), "active", true),
                admin.accessToken());
        return admin;
    }

    private List<String> tenantTables() {
        return jdbc.sql("""
                        select c.table_name
                        from information_schema.columns c
                        join information_schema.tables t using (table_schema, table_name)
                        where c.table_schema = 'public' and c.column_name = 'tenant_id' and t.table_type = 'BASE TABLE'
                        order by c.table_name
                        """)
                .query(String.class).list();
    }

    private List<String> tablesWithDataOf(Session session) {
        return tenantTables().stream()
                .filter(table -> jdbc.sql("select exists (select 1 from " + table + " where tenant_id = :tenant)")
                        .param("tenant", session.tenantId()).query(Boolean.class).single())
                .toList();
    }

    private boolean tenantExists(Session session) {
        return jdbc.sql("select exists (select 1 from tenants where id = :id)").param("id", session.tenantId())
                .query(Boolean.class).single();
    }

    private void archiveInThePast(Session session, Duration age) {
        jdbc.sql("update tenants set archived_at = :at, subscription_status = 'CANCELED' where id = :id")
                .param("at", Timestamp.from(Instant.now().minus(age)))
                .param("id", session.tenantId())
                .update();
    }

    private Session createMemberWithoutSubscription(Session admin) {
        setSubscription(admin.tenantId(), "ACTIVE", 3);
        Session member = createMember(admin, Role.VENDEDOR);
        setSubscription(admin.tenantId(), "INCOMPLETE", 3);
        return member;
    }

    private Response delete(Session session) {
        return delete(session, companyName(session));
    }

    private Response delete(Session session, String companyName) {
        return api.post("/api/settings/company/deletion", Map.of("companyName", companyName), session.accessToken());
    }

    private String companyName(Session session) {
        return me(session).path("tenant").path("name").asText();
    }

    private JsonNode me(Session session) {
        return api.get("/api/auth/me", session.accessToken()).body();
    }

    private Response refresh(Session session) {
        return api.post("/api/auth/refresh", Map.of("refreshToken", session.refreshToken()), null);
    }

    private Response requestLogin(Session session) {
        return api.post("/api/auth/login", Map.of("email", session.email(), "password", PASSWORD), null);
    }

    private Response register(Session person) {
        return api.post("/api/auth/register", Map.of("companyName", "Nova empresa", "name", "Ignorado",
                "email", person.email(), "password", PASSWORD), null);
    }

    private Response configureWhatsApp(Session admin, String phoneNumberId) {
        return api.put("/api/settings/whatsapp", Map.of("phoneNumberId", phoneNumberId, "accessToken", "token-de-teste"),
                admin.accessToken());
    }

    private void receiveMessage(String phoneNumberId) {
        String contact = uniquePhone();
        Response received = sendWhatsAppWebhook(toJson(Map.of("object", "whatsapp_business_account", "entry", List.of(
                Map.of("id", "WABA_ID", "changes", List.of(Map.of("field", "messages", "value", Map.of(
                        "messaging_product", "whatsapp",
                        "metadata", Map.of("display_phone_number", "551140000000", "phone_number_id", phoneNumberId),
                        "contacts", List.of(Map.of("wa_id", contact, "profile", Map.of("name", "Cliente"))),
                        "messages", List.of(Map.of("from", contact, "id", uniqueId("wamid."),
                                "timestamp", String.valueOf(Instant.now().getEpochSecond()), "type", "text",
                                "text", Map.of("body", "Olá")))))))))));
        assertThat(received.status()).isEqualTo(200);
    }
}
