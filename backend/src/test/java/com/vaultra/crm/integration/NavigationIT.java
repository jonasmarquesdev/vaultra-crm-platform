package com.vaultra.crm.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.vaultra.crm.integration.support.Api.Response;
import com.vaultra.crm.integration.support.IntegrationTest;
import com.vaultra.crm.integration.support.Session;
import com.vaultra.crm.user.Role;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contadores do menu: tarefas atrasadas (mesma visibilidade da tela de follow-ups) e conversas não lidas.
 */
class NavigationIT extends IntegrationTest {

    private static final Duration ONE_DAY = Duration.ofDays(1);

    @Test
    void contadoresExigemAutenticacao() {
        assertThat(api.get("/api/navigation/counts", null).status()).isEqualTo(401);
    }

    @Test
    void contaSoTarefasPendentesComPrazoVencido() {
        Session admin = registerActiveTenant();
        assertCounts(admin, 0, 0);

        String overdue = createFollowUp(admin, Instant.now().minus(ONE_DAY), null);
        createFollowUp(admin, Instant.now().minus(ONE_DAY), null);
        createFollowUp(admin, Instant.now().plus(ONE_DAY), null);
        assertCounts(admin, 2, 0);

        api.patch("/api/follow-ups/" + overdue + "/complete", null, admin.accessToken());
        assertCounts(admin, 1, 0);

        api.patch("/api/follow-ups/" + overdue + "/reopen", null, admin.accessToken());
        assertCounts(admin, 2, 0);
    }

    @Test
    void vendedorContaSoAsPropriasTarefasEAdminContaAsDaEmpresa() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        createFollowUp(admin, Instant.now().minus(ONE_DAY), null);
        createFollowUp(admin, Instant.now().minus(ONE_DAY), seller.userId());

        assertCounts(admin, 2, 0);
        assertCounts(seller, 1, 0);
    }

    @Test
    void contaConversasNaoLidasDaEmpresaENaoMensagens() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        Session otherTenant = registerActiveTenant();
        String phoneNumberId = uniqueId("pn");
        api.put("/api/settings/whatsapp", Map.of("phoneNumberId", phoneNumberId, "accessToken", "EAAG-nav"),
                admin.accessToken());

        String contact = uniquePhone();
        receiveMessage(phoneNumberId, contact);
        receiveMessage(phoneNumberId, contact);
        receiveMessage(phoneNumberId, uniquePhone());

        // Três mensagens em duas conversas. A caixa de entrada é compartilhada: todos veem o mesmo número.
        assertCounts(admin, 0, 2);
        assertCounts(seller, 0, 2);
        assertCounts(otherTenant, 0, 0);

        JsonNode conversations = api.get("/api/conversations", admin.accessToken()).body().path("content");
        api.post("/api/conversations/" + conversations.get(0).path("id").asText() + "/read", null, seller.accessToken());
        assertCounts(admin, 0, 1);
    }

    // ---------------------------------------------------------------- auxiliares

    private void assertCounts(Session session, int overdueFollowUps, int unreadConversations) {
        Response response = api.get("/api/navigation/counts", session.accessToken());
        assertThat(response.status()).as(response.toString()).isEqualTo(200);
        assertThat(response.body().path("overdueFollowUps").asInt(-1)).isEqualTo(overdueFollowUps);
        assertThat(response.body().path("unreadConversations").asInt(-1)).isEqualTo(unreadConversations);
    }

    private String createFollowUp(Session session, Instant dueAt, UUID assigneeId) {
        Map<String, Object> body = new HashMap<>(Map.of("title", "Retornar contato", "dueAt", dueAt.toString()));
        if (assigneeId != null) {
            body.put("assigneeId", assigneeId);
        }
        Response response = api.post("/api/follow-ups", body, session.accessToken());
        assertThat(response.status()).as(response.toString()).isEqualTo(201);
        return response.text("id");
    }

    private void receiveMessage(String phoneNumberId, String waId) {
        Response response = sendWhatsAppWebhook(toJson(Map.of("object", "whatsapp_business_account", "entry",
                List.of(Map.of("id", "WABA", "changes", List.of(Map.of("field", "messages", "value", Map.of(
                        "messaging_product", "whatsapp",
                        "metadata", Map.of("display_phone_number", "5511", "phone_number_id", phoneNumberId),
                        "messages", List.of(Map.of("from", waId, "id", uniqueId("wamid."),
                                "timestamp", String.valueOf(Instant.now().getEpochSecond()),
                                "type", "text", "text", Map.of("body", "Olá")))))))))));
        assertThat(response.status()).as(response.toString()).isEqualTo(200);
    }
}
