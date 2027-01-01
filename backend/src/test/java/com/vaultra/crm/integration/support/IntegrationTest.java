package com.vaultra.crm.integration.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vaultra.crm.integration.support.Api.Response;
import com.vaultra.crm.user.Role;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Base dos testes de integração: a aplicação completa sobe em porta aleatória contra um PostgreSQL real
 * (com as migrations do Flyway) e os testes fazem chamadas HTTP de verdade.
 * <p>
 * Todas as classes compartilham o mesmo contexto Spring e o mesmo banco. Por isso cada teste cria a
 * própria empresa (e-mails, telefones e ids externos únicos) em vez de limpar tabelas.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class IntegrationTest {

    protected static final String PASSWORD = "senha-forte-123";
    protected static final String STRIPE_WEBHOOK_SECRET = "whsec_integration_test";
    protected static final String WHATSAPP_APP_SECRET = "integration-app-secret";
    protected static final String WHATSAPP_VERIFY_TOKEN = "integration-verify-token";

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", TestDatabase::jdbcUrl);
        registry.add("spring.datasource.username", () -> TestDatabase.APP_USER);
        registry.add("spring.datasource.password", () -> TestDatabase.APP_PASSWORD);
        registry.add("spring.flyway.user", () -> TestDatabase.ADMIN_USER);
        registry.add("spring.flyway.password", () -> "postgres");
        registry.add("app.jwt.secret", () -> Base64.getEncoder().encodeToString(
                "chave-jwt-de-teste-com-mais-de-256-bits-para-hs256".getBytes(StandardCharsets.UTF_8)));
        registry.add("app.encryption.key", () -> Base64.getEncoder().encodeToString(
                "chave-aes-de-teste-com-32-bytes!".getBytes(StandardCharsets.UTF_8)));
        registry.add("app.public-api-url", () -> "https://api.teste.com/");
        // Explícitos para não herdar valores de um backend/.env local.
        registry.add("app.billing.enforce-subscription", () -> "true");
        registry.add("app.billing.default-seats", () -> "3");
        registry.add("app.stripe.secret-key", () -> "");
        registry.add("app.stripe.price-id", () -> "");
        registry.add("app.stripe.webhook-secret", () -> STRIPE_WEBHOOK_SECRET);
        registry.add("app.whatsapp.app-secret", () -> WHATSAPP_APP_SECRET);
        registry.add("app.whatsapp.verify-token", () -> WHATSAPP_VERIFY_TOKEN);
        registry.add("app.whatsapp.graph-api-base-url", FakeWhatsAppCloudApi::baseUrl);
        registry.add("app.whatsapp.graph-api-version", () -> "v23.0");
    }

    @LocalServerPort
    private int port;

    @Autowired
    protected ObjectMapper mapper;

    /**
     * Conexão de superusuário, que ignora o RLS: para preparar cenários e conferir o banco. A aplicação usa outra
     * conexão ({@code vaultra_app}), sujeita às políticas.
     */
    protected final JdbcClient jdbc = TestDatabase.adminJdbc();

    protected Api api;

    @BeforeEach
    void setUpApi() {
        api = new Api(port, mapper);
    }

    // ---------------------------------------------------------------- empresas e usuários

    /** Cadastra uma empresa nova; a assinatura começa INCOMPLETE. */
    protected Session registerTenant() {
        return registerTenant(Map.of());
    }

    /** Cadastro com campos extras (ex.: {@code catalogPreset}, {@code catalogItems}). */
    protected Session registerTenant(Map<String, Object> extra) {
        String email = uniqueEmail("admin");
        Map<String, Object> body = new HashMap<>(extra);
        body.put("companyName", "Empresa " + email);
        body.put("name", "Admin Teste");
        body.put("email", email);
        body.put("password", PASSWORD);
        Response response = api.post("/api/auth/register", body, null);
        assertThat(response.status()).as(response.toString()).isEqualTo(201);
        return Session.from(response.body(), email);
    }

    /** Cadastra uma empresa e libera o acesso diretamente no banco (sem passar pelo Stripe). */
    protected Session registerActiveTenant() {
        Session admin = registerTenant();
        setSubscription(admin.tenantId(), "ACTIVE", 10);
        return admin;
    }

    protected void setSubscription(UUID tenantId, String status, int seatLimit) {
        jdbc.sql("update tenants set subscription_status = :status, seat_limit = :seats where id = :id")
                .param("status", status)
                .param("seats", seatLimit)
                .param("id", tenantId)
                .update();
    }

    /** Cria um membro da equipe pelo endpoint de administração e faz login com ele. */
    protected Session createMember(Session admin, Role role) {
        String email = uniqueEmail(role.name().toLowerCase());
        Response created = api.post("/api/team", Map.of(
                "name", "Membro " + role.name(),
                "email", email,
                "password", PASSWORD,
                "role", role.name()), admin.accessToken());
        assertThat(created.status()).as(created.toString()).isEqualTo(201);
        return login(email);
    }

    protected Session login(String email) {
        Response response = api.post("/api/auth/login", Map.of("email", email, "password", PASSWORD), null);
        assertThat(response.status()).as(response.toString()).isEqualTo(200);
        return Session.from(response.body(), email);
    }

    /** Troca a empresa ativa da sessão; a anterior deixa de valer. */
    protected Session switchTo(Session session, UUID tenantId) {
        Response response = requestSwitch(session, tenantId);
        assertThat(response.status()).as(response.toString()).isEqualTo(200);
        return Session.from(response.body(), session.email());
    }

    protected Response requestSwitch(Session session, UUID tenantId) {
        return api.post("/api/auth/switch-tenant", Map.of("refreshToken", session.refreshToken(), "tenantId", tenantId),
                null);
    }

    protected UUID createLead(Session session, String name, String phone) {
        Map<String, Object> body = new HashMap<>(Map.of("name", name, "source", "REFERRAL"));
        if (phone != null) {
            body.put("phone", phone);
        }
        Response response = api.post("/api/leads", body, session.accessToken());
        assertThat(response.status()).as(response.toString()).isEqualTo(201);
        return UUID.fromString(response.text("id"));
    }

    // ---------------------------------------------------------------- valores únicos

    protected static String uniqueEmail(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8) + "@teste.com";
    }

    /** Telefone no formato wa_id (dígitos), único por teste. */
    protected static String uniquePhone() {
        return "55119" + ThreadLocalRandom.current().nextLong(10_000_000L, 99_999_999L);
    }

    protected static String uniqueId(String prefix) {
        return prefix + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }

    // ---------------------------------------------------------------- webhooks assinados

    /** Header {@code Stripe-Signature}: {@code t=<epoch>,v1=HMAC_SHA256(secret, "<epoch>.<payload>")}. */
    protected static String stripeSignature(String payload) {
        long timestamp = Instant.now().getEpochSecond();
        return "t=" + timestamp + ",v1=" + hmacSha256Hex(STRIPE_WEBHOOK_SECRET, timestamp + "." + payload);
    }

    /** Header {@code X-Hub-Signature-256}: {@code sha256=HMAC_SHA256(appSecret, payload)}. */
    protected static String whatsAppSignature(String payload) {
        return "sha256=" + hmacSha256Hex(WHATSAPP_APP_SECRET, payload);
    }

    protected Response sendStripeEvent(String type, Map<String, Object> dataObject) {
        return sendStripePayload(stripeEventPayload(uniqueId("evt_"), type, dataObject));
    }

    /** Evento no formato entregue pelo Stripe (o {@code api_version} está sempre presente). */
    protected String stripeEventPayload(String eventId, String type, Map<String, Object> dataObject) {
        return toJson(Map.of(
                "id", eventId,
                "object", "event",
                "api_version", "2025-01-01",
                "created", Instant.now().getEpochSecond(),
                "type", type,
                "livemode", false,
                "pending_webhooks", 1,
                "data", Map.of("object", dataObject)));
    }

    protected Response sendStripePayload(String payload) {
        return api.postRaw("/api/webhooks/stripe", payload, Map.of(
                "Content-Type", "application/json",
                "Stripe-Signature", stripeSignature(payload)));
    }

    protected Response sendWhatsAppWebhook(String payload) {
        return api.postRaw("/api/webhooks/whatsapp", payload, Map.of(
                "Content-Type", "application/json",
                "X-Hub-Signature-256", whatsAppSignature(payload)));
    }

    protected String toJson(Object value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalArgumentException(e);
        }
    }

    private static String hmacSha256Hex(String secret, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
