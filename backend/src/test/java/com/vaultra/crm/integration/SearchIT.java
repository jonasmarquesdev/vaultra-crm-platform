package com.vaultra.crm.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.vaultra.crm.integration.support.Api.Response;
import com.vaultra.crm.integration.support.IntegrationTest;
import com.vaultra.crm.integration.support.Session;
import com.vaultra.crm.user.Role;
import org.junit.jupiter.api.Test;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Busca global: leads, conversas e oportunidades num só pedido, com a mesma visibilidade das telas de cada módulo.
 */
class SearchIT extends IntegrationTest {

    @Test
    void buscaExigeAutenticacao() {
        assertThat(api.get("/api/search?q=ana", null).status()).isEqualTo(401);
    }

    @Test
    void encontraLeadConversaEOportunidadePeloNome() {
        Session admin = registerActiveTenant();
        String waId = uniquePhone();
        UUID lead = createLead(admin, "Fernanda Albuquerque", "+" + waId);
        UUID deal = createDeal(admin, lead, "Previdência da família");
        createLead(admin, "Outra Pessoa", null);
        receiveMessage(admin, waId, "Fernanda Albuquerque", "Oi, tudo bem?");

        JsonNode result = search(admin, "fernanda");

        assertThat(ids(result, "leads")).containsExactly(lead.toString());
        assertThat(result.path("conversations")).hasSize(1);
        assertThat(result.path("conversations").get(0).path("contactPhone").asText()).isEqualTo(waId);
        assertThat(result.path("conversations").get(0).path("lastMessagePreview").asText()).isEqualTo("Oi, tudo bem?");
        // A oportunidade aparece pelo nome do lead, mesmo sem ele no título.
        assertThat(ids(result, "deals")).containsExactly(deal.toString());
        assertThat(result.path("deals").get(0).path("lead").path("name").asText()).isEqualTo("Fernanda Albuquerque");
        assertThat(result.path("deals").get(0).path("stageName").asText()).isEqualTo("Novo Lead");

        assertThat(ids(search(admin, "PREVIDÊNCIA"), "deals")).containsExactly(deal.toString());
    }

    @Test
    void telefoneFormatadoEncontraLeadEConversa() {
        Session admin = registerActiveTenant();
        String waId = uniquePhone();
        createLead(admin, "Plano 2", "+" + waId);
        createLead(admin, "Sem esse número", "+5521222222222");
        receiveMessage(admin, waId, "Contato", "Olá");

        String formatted = "(" + waId.substring(2, 4) + ") " + waId.substring(4, 9) + "-" + waId.substring(9);
        JsonNode byPhone = search(admin, formatted);
        assertThat(byPhone.path("leads")).hasSize(1);
        assertThat(byPhone.path("conversations")).hasSize(1);

        // Com letras, o número faz parte do nome: não traz quem só tem um 2 no telefone.
        JsonNode byName = search(admin, "Plano 2");
        assertThat(byName.path("leads")).hasSize(1);
        assertThat(byName.path("leads").get(0).path("name").asText()).isEqualTo("Plano 2");
        assertThat(byName.path("conversations")).isEmpty();
    }

    @Test
    void vendedorSoEncontraOQueJaVeNasTelas() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        UUID adminLead = createLead(admin, "Marcos do Admin", null);
        createDeal(admin, adminLead, "Negócio Marcos do Admin");
        UUID sellerLead = createLead(seller, "Marcos do Vendedor", null);
        UUID sellerDeal = createDeal(seller, sellerLead, "Negócio Marcos do Vendedor");
        receiveMessage(admin, uniquePhone(), "Marcos do WhatsApp", "Oi");

        JsonNode own = search(seller, "marcos");
        // O lead do WhatsApp ainda não tem responsável e a caixa de entrada é comum: os dois aparecem para todos.
        assertThat(own.path("leads")).extracting(lead -> lead.path("name").asText())
                .containsExactlyInAnyOrder("Marcos do Vendedor", "Marcos do WhatsApp");
        assertThat(own.path("conversations")).hasSize(1);
        assertThat(ids(own, "deals")).containsExactly(sellerDeal.toString());

        JsonNode all = search(admin, "marcos");
        assertThat(all.path("leads")).hasSize(3);
        assertThat(all.path("deals")).hasSize(2);
    }

    @Test
    void naoEncontraDadosDeOutraEmpresa() {
        Session tenantA = registerActiveTenant();
        Session tenantB = registerActiveTenant();
        UUID lead = createLead(tenantB, "Segredo da empresa B", null);
        createDeal(tenantB, lead, "Segredo da empresa B");
        receiveMessage(tenantB, uniquePhone(), "Segredo da empresa B", "Oi");

        assertThat(isEmpty(search(tenantA, "segredo"))).isTrue();
        assertThat(isEmpty(search(tenantB, "segredo"))).isFalse();
    }

    @Test
    void termoCurtoNaoBuscaECadaTipoTemLimite() {
        Session admin = registerActiveTenant();
        for (int i = 0; i < 7; i++) {
            createLead(admin, "Repetido " + i, null);
        }

        assertThat(isEmpty(search(admin, "r"))).isTrue();
        assertThat(isEmpty(search(admin, "   "))).isTrue();
        assertThat(search(admin, "repetido").path("leads")).hasSize(5);
    }

    // ---------------------------------------------------------------- auxiliares

    private JsonNode search(Session session, String term) {
        Response response = api.get("/api/search?q=" + URLEncoder.encode(term, StandardCharsets.UTF_8),
                session.accessToken());
        assertThat(response.status()).as(response.toString()).isEqualTo(200);
        return response.body();
    }

    private static List<String> ids(JsonNode result, String type) {
        List<String> ids = new ArrayList<>();
        result.path(type).forEach(item -> ids.add(item.path("id").asText()));
        return ids;
    }

    private static boolean isEmpty(JsonNode result) {
        return result.path("leads").isEmpty() && result.path("conversations").isEmpty()
                && result.path("deals").isEmpty();
    }

    private UUID createDeal(Session session, UUID leadId, String title) {
        Response response = api.post("/api/deals", Map.of("title", title, "leadId", leadId, "value", 1000),
                session.accessToken());
        assertThat(response.status()).as(response.toString()).isEqualTo(201);
        return UUID.fromString(response.text("id"));
    }

    private void receiveMessage(Session admin, String waId, String contactName, String text) {
        String phoneNumberId = uniqueId("pn");
        api.put("/api/settings/whatsapp", Map.of("phoneNumberId", phoneNumberId, "accessToken", "EAAG-busca"),
                admin.accessToken());
        Response response = sendWhatsAppWebhook(toJson(Map.of("object", "whatsapp_business_account", "entry",
                List.of(Map.of("id", "WABA", "changes", List.of(Map.of("field", "messages", "value", Map.of(
                        "messaging_product", "whatsapp",
                        "metadata", Map.of("display_phone_number", "5511", "phone_number_id", phoneNumberId),
                        "contacts", List.of(Map.of("wa_id", waId, "profile", Map.of("name", contactName))),
                        "messages", List.of(Map.of("from", waId, "id", uniqueId("wamid."),
                                "timestamp", String.valueOf(Instant.now().getEpochSecond()),
                                "type", "text", "text", Map.of("body", text)))))))))));
        assertThat(response.status()).as(response.toString()).isEqualTo(200);
    }
}
