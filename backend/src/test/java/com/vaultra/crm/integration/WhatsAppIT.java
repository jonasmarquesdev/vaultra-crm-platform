package com.vaultra.crm.integration;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.vaultra.crm.integration.support.Api.Response;
import com.vaultra.crm.integration.support.FakeWhatsAppCloudApi;
import com.vaultra.crm.integration.support.FakeWhatsAppCloudApi.RecordedRequest;
import com.vaultra.crm.integration.support.IntegrationTest;
import com.vaultra.crm.integration.support.Session;
import com.vaultra.crm.user.Role;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integração com a WhatsApp Cloud API: configuração do canal, webhooks recebidos e envio de mensagens
 * (a Cloud API é simulada por {@link FakeWhatsAppCloudApi}).
 */
class WhatsAppIT extends IntegrationTest {

    private static final String ACCESS_TOKEN = "EAAG-token-de-integracao";

    @Test
    void configuracaoGuardaTokenCifradoENaoOExpoe() {
        Session admin = registerActiveTenant();
        String phoneNumberId = uniqueId("pn");

        Response saved = configureChannel(admin, phoneNumberId);

        assertThat(saved.status()).isEqualTo(200);
        assertThat(saved.body().path("hasAccessToken").asBoolean()).isTrue();
        assertThat(saved.body().has("accessToken")).isFalse();
        String stored = jdbc.sql("select access_token_encrypted from whatsapp_channels where tenant_id = :tenant")
                .param("tenant", admin.tenantId()).query(String.class).single();
        assertThat(stored).doesNotContain("EAAG").isNotBlank();

        // Edição sem token mantém o token atual.
        Response edited = api.put("/api/settings/whatsapp", Map.of("phoneNumberId", phoneNumberId,
                "displayPhoneNumber", "+55 11 4000-0001"), admin.accessToken());
        assertThat(edited.status()).isEqualTo(200);
        assertThat(api.get("/api/settings/whatsapp", admin.accessToken()).text("displayPhoneNumber"))
                .isEqualTo("+55 11 4000-0001");
    }

    @Test
    void mesmoNumeroNaoPodeSerVinculadoADuasEmpresas() {
        Session tenantA = registerActiveTenant();
        Session tenantB = registerActiveTenant();
        String phoneNumberId = uniqueId("pn");
        configureChannel(tenantA, phoneNumberId);

        Response response = configureChannel(tenantB, phoneNumberId);

        assertThat(response.status()).isEqualTo(409);
        assertThat(response.text("code")).isEqualTo("PHONE_NUMBER_IN_USE");
    }

    @Test
    void verificacaoDoWebhookPelaMeta() {
        Response ok = api.get("/api/webhooks/whatsapp?hub.mode=subscribe&hub.verify_token=" + WHATSAPP_VERIFY_TOKEN
                + "&hub.challenge=1158201444", null);
        assertThat(ok.status()).isEqualTo(200);
        assertThat(ok.body().asText()).isEqualTo("1158201444");

        Response wrongToken = api.get("/api/webhooks/whatsapp?hub.mode=subscribe&hub.verify_token=errado"
                + "&hub.challenge=1", null);
        assertThat(wrongToken.status()).isEqualTo(403);
    }

    @Test
    void mensagemRecebidaCriaConversaELeadSemDuplicar() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        String phoneNumberId = uniqueId("pn");
        configureChannel(admin, phoneNumberId);
        String waId = uniquePhone();
        String payload = inboundPayload(phoneNumberId, waId, "Carlos Novo", uniqueId("wamid."), "Olá, quero uma consultoria");

        assertThat(sendWhatsAppWebhook(payload).status()).isEqualTo(200);
        assertThat(sendWhatsAppWebhook(payload).status()).isEqualTo(200); // a Meta reenvia webhooks

        JsonNode inbox = api.get("/api/conversations", admin.accessToken()).body();
        assertThat(inbox.path("totalElements").asLong()).isEqualTo(1);
        JsonNode conversation = inbox.path("content").get(0);
        assertThat(conversation.path("contactPhone").asText()).isEqualTo(waId);
        assertThat(conversation.path("unreadCount").asInt()).isEqualTo(1);
        assertThat(conversation.path("canSendFreeText").asBoolean()).isTrue();
        assertThat(conversation.path("lastMessagePreview").asText()).isEqualTo("Olá, quero uma consultoria");

        JsonNode messages = api.get("/api/conversations/" + conversation.path("id").asText() + "/messages",
                admin.accessToken()).body();
        assertThat(messages.size()).isEqualTo(1);
        assertThat(messages.get(0).path("direction").asText()).isEqualTo("INBOUND");
        assertThat(messages.get(0).path("status").asText()).isEqualTo("RECEIVED");

        // O contato virou um lead de origem WHATSAPP, sem responsável, visível para toda a equipe.
        Response lead = api.get("/api/leads/" + conversation.path("lead").path("id").asText(), seller.accessToken());
        assertThat(lead.status()).isEqualTo(200);
        assertThat(lead.text("name")).isEqualTo("Carlos Novo");
        assertThat(lead.text("source")).isEqualTo("WHATSAPP");
        assertThat(lead.body().path("owner").isNull()).isTrue();
    }

    @Test
    void mensagemDeContatoJaCadastradoVinculaAoLeadExistente() {
        Session admin = registerActiveTenant();
        String phoneNumberId = uniqueId("pn");
        configureChannel(admin, phoneNumberId);
        String waId = uniquePhone();
        UUID existingLead = createLead(admin, "Cliente Antigo", "+" + waId);

        sendWhatsAppWebhook(inboundPayload(phoneNumberId, waId, "Nome no WhatsApp", uniqueId("wamid."), "Oi"));

        JsonNode conversation = api.get("/api/conversations", admin.accessToken()).body().path("content").get(0);
        assertThat(conversation.path("lead").path("id").asText()).isEqualTo(existingLead.toString());
        assertThat(api.get("/api/leads", admin.accessToken()).body().path("totalElements").asLong()).isEqualTo(1);
    }

    @Test
    void webhookComAssinaturaInvalidaEhRecusado() {
        Session admin = registerActiveTenant();
        String phoneNumberId = uniqueId("pn");
        configureChannel(admin, phoneNumberId);
        String payload = inboundPayload(phoneNumberId, uniquePhone(), "Intruso", uniqueId("wamid."), "teste");

        Response response = api.postRaw("/api/webhooks/whatsapp", payload, Map.of(
                "Content-Type", "application/json", "X-Hub-Signature-256", "sha256=" + "0".repeat(64)));

        assertThat(response.status()).isEqualTo(401);
        assertThat(api.get("/api/conversations", admin.accessToken()).body().path("totalElements").asLong()).isZero();
    }

    @Test
    void numeroSemEmpresaVinculadaEhIgnorado() {
        String payload = inboundPayload(uniqueId("pn"), uniquePhone(), "Ninguém", uniqueId("wamid."), "teste");

        assertThat(sendWhatsAppWebhook(payload).status()).isEqualTo(200);
    }

    @Test
    void envioDeTextoUsaACloudApiEStatusEvoluiPeloWebhook() {
        Session admin = registerActiveTenant();
        String phoneNumberId = uniqueId("pn");
        configureChannel(admin, phoneNumberId);
        String waId = uniquePhone();
        String conversationId = receiveMessage(admin, phoneNumberId, waId);

        Response sent = api.post("/api/conversations/" + conversationId + "/messages",
                Map.of("type", "TEXT", "body", "Olá! Podemos agendar uma conversa?"), admin.accessToken());

        assertThat(sent.status()).isEqualTo(201);
        assertThat(sent.text("status")).isEqualTo("SENT");
        assertThat(sent.text("direction")).isEqualTo("OUTBOUND");
        assertThat(sent.body().path("sentBy").path("id").asText()).isEqualTo(admin.userId().toString());

        List<RecordedRequest> requests = FakeWhatsAppCloudApi.requestsFor(phoneNumberId);
        assertThat(requests).hasSize(1);
        assertThat(requests.getFirst().path()).isEqualTo("/v23.0/" + phoneNumberId + "/messages");
        assertThat(requests.getFirst().authorization()).isEqualTo("Bearer " + ACCESS_TOKEN);
        JsonNode requestBody = readJson(requests.getFirst().body());
        assertThat(requestBody.path("messaging_product").asText()).isEqualTo("whatsapp");
        assertThat(requestBody.path("to").asText()).isEqualTo(waId);
        assertThat(requestBody.path("type").asText()).isEqualTo("text");
        assertThat(requestBody.path("text").path("body").asText()).isEqualTo("Olá! Podemos agendar uma conversa?");

        String wamid = jdbc.sql("select external_id from messages where id = :id")
                .param("id", UUID.fromString(sent.text("id"))).query(String.class).single();
        assertThat(wamid).startsWith("wamid.FAKE-");

        sendWhatsAppWebhook(statusPayload(phoneNumberId, wamid, "delivered", waId));
        assertThat(messageStatus(sent.text("id"))).isEqualTo("DELIVERED");
        sendWhatsAppWebhook(statusPayload(phoneNumberId, wamid, "read", waId));
        assertThat(messageStatus(sent.text("id"))).isEqualTo("READ");
        // Status fora de ordem não faz a mensagem regredir.
        sendWhatsAppWebhook(statusPayload(phoneNumberId, wamid, "delivered", waId));
        assertThat(messageStatus(sent.text("id"))).isEqualTo("READ");
    }

    @Test
    void falhaNaCloudApiRegistraMensagemComoFalha() {
        Session admin = registerActiveTenant();
        String phoneNumberId = uniqueId(FakeWhatsAppCloudApi.FAILING_PREFIX);
        configureChannel(admin, phoneNumberId);
        String conversationId = receiveMessage(admin, phoneNumberId, uniquePhone());

        Response sent = api.post("/api/conversations/" + conversationId + "/messages",
                Map.of("type", "TEXT", "body", "Vai falhar"), admin.accessToken());

        assertThat(sent.status()).isEqualTo(201);
        assertThat(sent.text("status")).isEqualTo("FAILED");
        assertThat(sent.text("errorMessage")).contains("401");
    }

    @Test
    void foraDaJanelaDe24hSomenteTemplateEhPermitido() {
        Session admin = registerActiveTenant();
        String phoneNumberId = uniqueId("pn");
        configureChannel(admin, phoneNumberId);
        String waId = uniquePhone();
        UUID leadId = createLead(admin, "Lead para prospecção", waId);

        Response started = api.post("/api/conversations", Map.of("leadId", leadId), admin.accessToken());
        assertThat(started.status()).isEqualTo(201);
        assertThat(started.body().path("canSendFreeText").asBoolean()).isFalse();
        String conversationId = started.text("id");

        Response text = api.post("/api/conversations/" + conversationId + "/messages",
                Map.of("type", "TEXT", "body", "Oi!"), admin.accessToken());
        assertThat(text.status()).isEqualTo(422);
        assertThat(text.text("code")).isEqualTo("OUTSIDE_SERVICE_WINDOW");

        Response template = api.post("/api/conversations/" + conversationId + "/messages",
                Map.of("type", "TEMPLATE", "templateName", "boas_vindas", "languageCode", "pt_BR"), admin.accessToken());
        assertThat(template.status()).isEqualTo(201);
        assertThat(template.text("status")).isEqualTo("SENT");
        JsonNode requestBody = readJson(FakeWhatsAppCloudApi.requestsFor(phoneNumberId).getFirst().body());
        assertThat(requestBody.path("type").asText()).isEqualTo("template");
        assertThat(requestBody.path("template").path("name").asText()).isEqualTo("boas_vindas");
        assertThat(requestBody.path("template").path("language").path("code").asText()).isEqualTo("pt_BR");
    }

    @Test
    void envioSemTextoOuTemplateEhRejeitado() {
        Session admin = registerActiveTenant();
        String phoneNumberId = uniqueId("pn");
        configureChannel(admin, phoneNumberId);
        String conversationId = receiveMessage(admin, phoneNumberId, uniquePhone());

        Response response = api.post("/api/conversations/" + conversationId + "/messages",
                Map.of("type", "TEXT", "body", " "), admin.accessToken());

        assertThat(response.status()).isEqualTo(400);
    }

    @Test
    void iniciarConversaSemWhatsAppConfiguradoRetornaErro() {
        Session admin = registerActiveTenant();
        UUID leadId = createLead(admin, "Lead", uniquePhone());

        Response response = api.post("/api/conversations", Map.of("leadId", leadId), admin.accessToken());

        assertThat(response.status()).isEqualTo(422);
        assertThat(response.text("code")).isEqualTo("WHATSAPP_NOT_CONFIGURED");
    }

    @Test
    void marcarComoLidaZeraContador() {
        Session admin = registerActiveTenant();
        String phoneNumberId = uniqueId("pn");
        configureChannel(admin, phoneNumberId);
        String conversationId = receiveMessage(admin, phoneNumberId, uniquePhone());

        assertThat(api.post("/api/conversations/" + conversationId + "/read", null, admin.accessToken()).status())
                .isEqualTo(204);

        assertThat(api.get("/api/conversations/" + conversationId, admin.accessToken()).body().path("unreadCount")
                .asInt()).isZero();
    }

    @Test
    void mensagensQueChegamJuntasContamTodasComoNaoLidas() {
        Session admin = registerActiveTenant();
        String phoneNumberId = uniqueId("pn");
        configureChannel(admin, phoneNumberId);
        String waId = uniquePhone();
        String conversationId = receiveMessage(admin, phoneNumberId, waId);

        IntStream.range(0, 12).parallel().forEach(i ->
                sendWhatsAppWebhook(inboundPayload(phoneNumberId, waId, "Cliente", uniqueId("wamid."), "Parte " + i)));

        assertThat(conversation(admin, conversationId).path("unreadCount").asInt()).isEqualTo(13);
    }

    // ---------------------------------------------------------------- abas, encerrar e reabrir

    @Test
    void abasSeparamAbertasMinhasEEncerradas() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        Session colleague = createMember(admin, Role.ATENDENTE);
        Session otherTenant = registerActiveTenant();
        String phoneNumberId = uniqueId("pn");
        configureChannel(admin, phoneNumberId);
        String waiting = receiveMessage(admin, phoneNumberId, uniquePhone());
        String mine = receiveMessage(admin, phoneNumberId, uniquePhone());
        String hers = receiveMessage(admin, phoneNumberId, uniquePhone());
        String done = receiveMessage(admin, phoneNumberId, uniquePhone());
        sendText(seller, mine, "Oi!");
        sendText(colleague, hers, "Oi!");
        sendText(seller, done, "Resolvido");
        read(seller, done);
        assertThat(close(seller, done).status()).isEqualTo(200);

        assertThat(inbox(seller, "")).containsExactlyInAnyOrder(waiting, mine, hers, done);
        assertThat(inbox(seller, "?filter=OPEN")).containsExactlyInAnyOrder(waiting, mine, hers);
        assertThat(inbox(seller, "?filter=MINE")).containsExactly(mine);
        assertThat(inbox(colleague, "?filter=MINE")).containsExactly(hers);
        assertThat(inbox(admin, "?filter=MINE")).isEmpty();
        // As encerradas são de toda a equipe, como as abertas.
        assertThat(inbox(colleague, "?filter=CLOSED")).containsExactly(done);
        assertThat(inbox(seller, "?filter=CLOSED&search=cliente")).containsExactly(done);
        assertThat(inbox(seller, "?filter=CLOSED&search=ninguém")).isEmpty();

        assertCounts(seller, 3, 1);
        assertCounts(admin, 3, 0);
        assertCounts(otherTenant, 0, 0);
        assertThat(inbox(otherTenant, "?filter=CLOSED")).isEmpty();
        assertThat(api.get("/api/conversations?filter=OUTRA", seller.accessToken()).status()).isEqualTo(400);

        // A busca do topo do app não olha a aba: encontra a conversa encerrada também.
        assertThat(api.get("/api/search?q=cliente", admin.accessToken()).body().path("conversations")
                .findValuesAsText("id")).contains(done);
    }

    @Test
    void qualquerPessoaDaEquipeEncerraEReabre() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        Session agent = createMember(admin, Role.ATENDENTE);
        Session otherTenant = registerActiveTenant();
        String phoneNumberId = uniqueId("pn");
        configureChannel(admin, phoneNumberId);
        String conversationId = receiveMessage(admin, phoneNumberId, uniquePhone());
        sendText(seller, conversationId, "Oi!");

        // Com mensagem não lida, encerrar esconderia a mensagem.
        Response unread = close(agent, conversationId);
        assertThat(unread.status()).isEqualTo(409);
        assertThat(unread.text("code")).isEqualTo("CONVERSATION_HAS_UNREAD_MESSAGES");
        assertThat(status(conversationId)).isEqualTo("OPEN");

        read(agent, conversationId);
        Response closed = close(agent, conversationId);
        assertThat(closed.status()).isEqualTo(200);
        assertThat(closed.text("status")).isEqualTo("CLOSED");
        assertThat(close(agent, conversationId).status()).as("encerrar de novo não muda nada").isEqualTo(200);
        assertThat(assignee(conversationId)).as("encerrar mantém o responsável").isEqualTo(seller.userId());

        assertThat(close(otherTenant, conversationId).status()).isEqualTo(404);
        assertThat(reopen(otherTenant, conversationId).status()).isEqualTo(404);
        assertThat(status(conversationId)).isEqualTo("CLOSED");

        Response reopened = reopen(admin, conversationId);
        assertThat(reopened.status()).isEqualTo(200);
        assertThat(reopened.text("status")).isEqualTo("OPEN");
        assertThat(assignee(conversationId)).isEqualTo(seller.userId());
    }

    @Test
    void mensagemNovaReabreAConversaEncerradaComOMesmoResponsavel() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        Session agent = createMember(admin, Role.ATENDENTE);
        String phoneNumberId = uniqueId("pn");
        configureChannel(admin, phoneNumberId);
        String waId = uniquePhone();
        String conversationId = receiveMessage(admin, phoneNumberId, waId);
        sendText(seller, conversationId, "Oi!");
        read(seller, conversationId);

        close(seller, conversationId);
        receiveMessage(admin, phoneNumberId, waId);
        assertThat(status(conversationId)).isEqualTo("OPEN");
        assertThat(conversation(admin, conversationId).path("unreadCount").asInt()).isEqualTo(1);
        assertThat(assignee(conversationId)).isEqualTo(seller.userId());

        read(agent, conversationId);
        close(agent, conversationId);
        sendText(agent, conversationId, "Faltou um detalhe");
        assertThat(status(conversationId)).isEqualTo("OPEN");
        assertThat(assignee(conversationId)).isEqualTo(seller.userId());
    }

    /** Ou a mensagem chega antes, e encerrar é recusado, ou chega depois, e reabre: nunca fica não lida e encerrada. */
    @Test
    void encerrarNoInstanteEmQueChegaMensagemNaoAEsconde() {
        Session admin = registerActiveTenant();
        String phoneNumberId = uniqueId("pn");
        configureChannel(admin, phoneNumberId);
        String waId = uniquePhone();
        String conversationId = receiveMessage(admin, phoneNumberId, waId);

        for (int round = 0; round < 15; round++) {
            read(admin, conversationId);

            List.<Runnable>of(
                    () -> close(admin, conversationId),
                    () -> sendWhatsAppWebhook(inboundPayload(phoneNumberId, waId, "Cliente", uniqueId("wamid."), "Oi"))
            ).parallelStream().forEach(Runnable::run);

            assertThat(conversation(admin, conversationId).path("unreadCount").asInt()).isEqualTo(1);
            assertThat(status(conversationId)).isEqualTo("OPEN");
        }
    }

    // ---------------------------------------------------------------- responsável pela conversa

    @Test
    void quemRespondePrimeiroAssumeAConversaEOLead() {
        Session admin = registerActiveTenant();
        Session first = createMember(admin, Role.VENDEDOR);
        Session second = createMember(admin, Role.ATENDENTE);
        String phoneNumberId = uniqueId("pn");
        configureChannel(admin, phoneNumberId);
        String conversationId = receiveMessage(admin, phoneNumberId, uniquePhone());
        String leadId = conversation(admin, conversationId).path("lead").path("id").asText();
        assertThat(conversation(admin, conversationId).path("assignee").isNull()).isTrue();

        // Abrir a conversa não basta para assumir.
        api.post("/api/conversations/" + conversationId + "/read", null, second.accessToken());
        sendText(first, conversationId, "Oi! Posso ajudar?");

        assertThat(assignee(conversationId)).isEqualTo(first.userId());
        assertThat(leadOwner(leadId)).isEqualTo(first.userId());
        assertThat(conversation(second, conversationId).path("assignee").path("id").asText())
                .isEqualTo(first.userId().toString());
        // O lead sai da fila da equipe, mas a conversa continua na caixa de todos.
        assertThat(api.get("/api/leads/" + leadId, second.accessToken()).status()).isEqualTo(404);

        sendText(second, conversationId, "Complementando");
        sendText(admin, conversationId, "Eu também");
        assertThat(assignee(conversationId)).isEqualTo(first.userId());
        assertThat(leadOwner(leadId)).isEqualTo(first.userId());
    }

    @Test
    void respostaRecusadaPeloWhatsAppNaoAssume() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        String phoneNumberId = uniqueId(FakeWhatsAppCloudApi.FAILING_PREFIX);
        configureChannel(admin, phoneNumberId);
        String conversationId = receiveMessage(admin, phoneNumberId, uniquePhone());

        sendText(seller, conversationId, "Não vai sair");

        assertThat(conversation(admin, conversationId).path("assignee").isNull()).isTrue();
    }

    @Test
    void respostasSimultaneasTemUmResponsavelSo() {
        Session admin = registerActiveTenant();
        List<Session> sellers = List.of(createMember(admin, Role.VENDEDOR), createMember(admin, Role.VENDEDOR),
                createMember(admin, Role.ATENDENTE));
        String phoneNumberId = uniqueId("pn");
        configureChannel(admin, phoneNumberId);

        for (int round = 0; round < 5; round++) {
            String conversationId = receiveMessage(admin, phoneNumberId, uniquePhone());
            String leadId = conversation(admin, conversationId).path("lead").path("id").asText();

            sellers.parallelStream().forEach(seller -> sendText(seller, conversationId, "Oi!"));

            assertThat(assignee(conversationId)).isNotNull().isEqualTo(leadOwner(leadId));
        }
    }

    @Test
    void conversaDeLeadConhecidoNasceComOResponsavelDele() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        String phoneNumberId = uniqueId("pn");
        configureChannel(admin, phoneNumberId);
        String waId = uniquePhone();
        createLead(seller, "Cliente da vendedora", waId);

        String received = receiveMessage(admin, phoneNumberId, waId);
        assertThat(assignee(received)).isEqualTo(seller.userId());

        UUID prospect = createLead(seller, "Prospecção", uniquePhone());
        Response started = api.post("/api/conversations", Map.of("leadId", prospect), admin.accessToken());
        assertThat(started.body().path("assignee").path("id").asText()).isEqualTo(seller.userId().toString());
    }

    @Test
    void administradorTrocaOResponsavelEOLeadVaiJunto() {
        Session admin = registerActiveTenant();
        Session first = createMember(admin, Role.VENDEDOR);
        Session second = createMember(admin, Role.VENDEDOR);
        Session former = createMember(admin, Role.VENDEDOR);
        api.patch("/api/team/" + former.userId(), Map.of("active", false), admin.accessToken());
        Session otherTenant = registerActiveTenant();
        String phoneNumberId = uniqueId("pn");
        configureChannel(admin, phoneNumberId);
        String waId = uniquePhone();
        UUID lead = createLead(first, "Cliente", waId);
        String conversationId = receiveMessage(admin, phoneNumberId, waId);

        Response changed = assign(admin, conversationId, second.userId());
        assertThat(changed.status()).as(changed.toString()).isEqualTo(200);
        assertThat(changed.body().path("assignee").path("id").asText()).isEqualTo(second.userId().toString());
        assertThat(assignee(conversationId)).isEqualTo(second.userId());
        assertThat(leadOwner(lead.toString())).isEqualTo(second.userId());

        assertThat(assign(first, conversationId, first.userId()).status()).isEqualTo(403);
        assertThat(assign(admin, conversationId, former.userId()).status()).isEqualTo(404);
        assertThat(assign(admin, conversationId, otherTenant.userId()).status()).isEqualTo(404);
        assertThat(assign(otherTenant, conversationId, otherTenant.userId()).status()).isEqualTo(404);
        assertThat(assign(admin, conversationId, null).status()).isEqualTo(400);
        assertThat(assignee(conversationId)).isEqualTo(second.userId());

        // No sentido contrário: trocar o responsável na tela de Leads passa a conversa.
        api.put("/api/leads/" + lead, Map.of("name", "Cliente", "source", "REFERRAL", "phone", waId,
                "ownerId", first.userId()), admin.accessToken());
        assertThat(assignee(conversationId)).isEqualTo(first.userId());
    }

    @Test
    void conversaSemLeadMantemResponsavelProprio() {
        Session admin = registerActiveTenant();
        Session first = createMember(admin, Role.VENDEDOR);
        Session second = createMember(admin, Role.VENDEDOR);
        String phoneNumberId = uniqueId("pn");
        configureChannel(admin, phoneNumberId);
        String waId = uniquePhone();
        UUID lead = createLead(first, "Vai ser excluído", waId);
        String conversationId = receiveMessage(admin, phoneNumberId, waId);

        api.delete("/api/leads/" + lead, admin.accessToken());

        assertThat(conversation(admin, conversationId).path("lead").isNull()).isTrue();
        assertThat(assignee(conversationId)).isEqualTo(first.userId());
        assertThat(assign(admin, conversationId, second.userId()).status()).isEqualTo(200);
        assertThat(assignee(conversationId)).isEqualTo(second.userId());
    }

    // ---------------------------------------------------------------- auxiliares

    private List<String> inbox(Session session, String query) {
        Response response = api.get("/api/conversations" + query, session.accessToken());
        assertThat(response.status()).as(response.toString()).isEqualTo(200);
        List<String> ids = new ArrayList<>();
        response.body().path("content").forEach(conversation -> ids.add(conversation.path("id").asText()));
        return ids;
    }

    private void assertCounts(Session session, int open, int mine) {
        assertThat(api.get("/api/conversations/counts", session.accessToken()).body())
                .isEqualTo(mapper.valueToTree(Map.of("open", open, "mine", mine)));
    }

    private Response close(Session session, String conversationId) {
        return api.patch("/api/conversations/" + conversationId + "/close", null, session.accessToken());
    }

    private Response reopen(Session session, String conversationId) {
        return api.patch("/api/conversations/" + conversationId + "/reopen", null, session.accessToken());
    }

    private void read(Session session, String conversationId) {
        assertThat(api.post("/api/conversations/" + conversationId + "/read", null, session.accessToken()).status())
                .isEqualTo(204);
    }

    private String status(String conversationId) {
        return jdbc.sql("select status from conversations where id = :id")
                .param("id", UUID.fromString(conversationId)).query(String.class).single();
    }

    private JsonNode conversation(Session session, String conversationId) {
        return api.get("/api/conversations/" + conversationId, session.accessToken()).body();
    }

    private Response assign(Session session, String conversationId, UUID assigneeId) {
        Map<String, Object> body = new HashMap<>();
        body.put("assigneeId", assigneeId);
        return api.put("/api/conversations/" + conversationId + "/assignee", body, session.accessToken());
    }

    private void sendText(Session session, String conversationId, String text) {
        Response response = api.post("/api/conversations/" + conversationId + "/messages",
                Map.of("type", "TEXT", "body", text), session.accessToken());
        assertThat(response.status()).as(response.toString()).isEqualTo(201);
    }

    private UUID assignee(String conversationId) {
        return jdbc.sql("select assignee_id from conversations where id = :id")
                .param("id", UUID.fromString(conversationId)).query(UUID.class).single();
    }

    private UUID leadOwner(String leadId) {
        return jdbc.sql("select owner_id from leads where id = :id")
                .param("id", UUID.fromString(leadId)).query(UUID.class).single();
    }

    private Response configureChannel(Session admin, String phoneNumberId) {
        return api.put("/api/settings/whatsapp", Map.of("phoneNumberId", phoneNumberId,
                "displayPhoneNumber", "+55 11 4000-0000", "accessToken", ACCESS_TOKEN), admin.accessToken());
    }

    /** Simula uma mensagem do cliente (abre a janela de 24h) e devolve o id da conversa. */
    private String receiveMessage(Session admin, String phoneNumberId, String waId) {
        sendWhatsAppWebhook(inboundPayload(phoneNumberId, waId, "Cliente", uniqueId("wamid."), "Olá"));
        return inbox(admin, "?search=" + waId).getFirst();
    }

    private String messageStatus(String messageId) {
        return jdbc.sql("select status from messages where id = :id")
                .param("id", UUID.fromString(messageId)).query(String.class).single();
    }

    private String inboundPayload(String phoneNumberId, String waId, String name, String wamid, String text) {
        return webhook(phoneNumberId, Map.of(
                "contacts", List.of(Map.of("wa_id", waId, "profile", Map.of("name", name))),
                "messages", List.of(Map.of(
                        "from", waId, "id", wamid, "timestamp", String.valueOf(Instant.now().getEpochSecond()),
                        "type", "text", "text", Map.of("body", text)))));
    }

    private String statusPayload(String phoneNumberId, String wamid, String status, String recipient) {
        return webhook(phoneNumberId, Map.of("statuses", List.of(Map.of(
                "id", wamid, "status", status, "recipient_id", recipient,
                "timestamp", String.valueOf(Instant.now().getEpochSecond())))));
    }

    private String webhook(String phoneNumberId, Map<String, Object> content) {
        Map<String, Object> value = new HashMap<>(content);
        value.put("messaging_product", "whatsapp");
        value.put("metadata", Map.of("display_phone_number", "551140000000", "phone_number_id", phoneNumberId));
        return toJson(Map.of(
                "object", "whatsapp_business_account",
                "entry", List.of(Map.of("id", "WABA_ID", "changes", List.of(Map.of("field", "messages", "value", value))))));
    }

    private JsonNode readJson(String json) {
        try {
            return mapper.readTree(json);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException(e);
        }
    }
}
