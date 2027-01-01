package com.vaultra.crm.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.vaultra.crm.integration.support.Api.Response;
import com.vaultra.crm.integration.support.IntegrationTest;
import com.vaultra.crm.integration.support.Session;
import com.vaultra.crm.user.Role;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Stream SSE: o cliente conectado recebe em tempo real as mensagens da própria empresa, e só delas.
 */
class RealtimeIT extends IntegrationTest {

    @Test
    void streamSemTokenRetorna401() {
        assertThat(api.get("/api/realtime/stream", null).status()).isEqualTo(401);
    }

    @Test
    void mensagemRecebidaEhEntregueSomenteAosClientesDaEmpresa() throws Exception {
        Session admin = registerActiveTenant();
        Session otherTenant = registerActiveTenant();
        String phoneNumberId = uniqueId("pn");
        api.put("/api/settings/whatsapp", Map.of("phoneNumberId", phoneNumberId, "accessToken", "EAAG-sse"),
                admin.accessToken());

        try (SseConnection own = SseConnection.open(this, admin); SseConnection other = SseConnection.open(this, otherTenant)) {
            assertThat(own.nextEvent(Duration.ofSeconds(5))).isEqualTo(new SseEvent("ready", "ok"));
            assertThat(other.nextEvent(Duration.ofSeconds(5))).isEqualTo(new SseEvent("ready", "ok"));

            String waId = uniquePhone();
            sendWhatsAppWebhook(toJson(Map.of("object", "whatsapp_business_account", "entry", List.of(Map.of(
                    "id", "WABA", "changes", List.of(Map.of("field", "messages", "value", Map.of(
                            "messaging_product", "whatsapp",
                            "metadata", Map.of("display_phone_number", "5511", "phone_number_id", phoneNumberId),
                            "messages", List.of(Map.of("from", waId, "id", uniqueId("wamid."),
                                    "timestamp", String.valueOf(Instant.now().getEpochSecond()),
                                    "type", "text", "text", Map.of("body", "Mensagem em tempo real")))))))))));

            SseEvent created = own.nextEvent(Duration.ofSeconds(5));
            assertThat(created).isNotNull();
            assertThat(created.name()).isEqualTo("message.created");
            JsonNode message = mapper.readTree(created.data());
            assertThat(message.path("body").asText()).isEqualTo("Mensagem em tempo real");
            assertThat(message.path("direction").asText()).isEqualTo("INBOUND");

            SseEvent conversation = own.nextEvent(Duration.ofSeconds(5));
            assertThat(conversation.name()).isEqualTo("conversation.updated");
            assertThat(mapper.readTree(conversation.data()).path("contactPhone").asText()).isEqualTo(waId);

            // Número novo: o lead nasce sem responsável, e as telas recebem só os ids.
            JsonNode conversationJson = mapper.readTree(conversation.data());
            String leadId = conversationJson.path("lead").path("id").asText();
            SseEvent leadUpdated = own.nextEvent(Duration.ofSeconds(5));
            assertThat(leadUpdated.name()).isEqualTo("lead.updated");
            assertThat(mapper.readTree(leadUpdated.data())).isEqualTo(mapper.valueToTree(Map.of("id", leadId)));
            SseEvent leadReceived = own.nextEvent(Duration.ofSeconds(5));
            assertThat(leadReceived.name()).isEqualTo("lead.received");
            assertThat(mapper.readTree(leadReceived.data())).isEqualTo(mapper.valueToTree(
                    Map.of("id", leadId, "conversationId", conversationJson.path("id").asText())));

            // Um administrador assume: a conversa e o lead mudam, no mesmo momento, para quem está com a tela aberta.
            String conversationId = conversationJson.path("id").asText();
            SseEvent adminNotification = own.nextEvent(Duration.ofSeconds(5));
            assertThat(adminNotification.name()).isEqualTo("notification.created");
            api.put("/api/conversations/" + conversationId + "/assignee", Map.of("assigneeId", admin.userId()),
                    admin.accessToken());
            SseEvent assigned = own.nextEvent(Duration.ofSeconds(5));
            assertThat(assigned.name()).isEqualTo("conversation.updated");
            assertThat(mapper.readTree(assigned.data()).path("assignee").path("id").asText())
                    .isEqualTo(admin.userId().toString());
            assertLeadUpdated(own, UUID.fromString(leadId));

            api.post("/api/conversations/" + conversationId + "/read", null, admin.accessToken());
            assertThat(own.nextEvent(Duration.ofSeconds(5)).name()).isEqualTo("conversation.updated");
            for (String[] change : new String[][]{{"close", "CLOSED"}, {"reopen", "OPEN"}}) {
                api.patch("/api/conversations/" + conversationId + "/" + change[0], null, admin.accessToken());
                SseEvent statusChanged = own.nextEvent(Duration.ofSeconds(5));
                assertThat(statusChanged.name()).isEqualTo("conversation.updated");
                assertThat(mapper.readTree(statusChanged.data()).path("status").asText()).isEqualTo(change[1]);
            }

            assertThat(other.nextEvent(Duration.ofMillis(800))).as("evento vazou para outra empresa").isNull();
        }
    }

    @Test
    void leadDoSiteChegaAQuemEstaComATelaAbertaSemConversa() throws Exception {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        String submitUrl = api.put("/api/settings/site-form", Map.of("domains", List.of("exemplo.com.br"), "active", true),
                admin.accessToken()).text("submitUrl");

        try (SseConnection screen = SseConnection.open(this, seller)) {
            assertThat(screen.nextEvent(Duration.ofSeconds(5))).isEqualTo(new SseEvent("ready", "ok"));

            api.postRaw(submitUrl.substring(submitUrl.indexOf("/api/site/")), toJson(Map.of("name", "Rui", "phone", uniquePhone(),
                            "consent", true)),
                    Map.of("Content-Type", "application/json", "Origin", "https://exemplo.com.br",
                            "X-Forwarded-For", "192.0.2.10"));

            SseEvent recorded = screen.nextEvent(Duration.ofSeconds(5));
            assertThat(recorded.name()).isEqualTo("interaction.updated");
            String leadId = mapper.readTree(recorded.data()).path("leadId").asText();
            assertLeadUpdated(screen, UUID.fromString(leadId));
            SseEvent received = screen.nextEvent(Duration.ofSeconds(5));
            assertThat(received.name()).isEqualTo("lead.received");
            assertThat(mapper.readTree(received.data()).path("id").asText()).isEqualTo(leadId);
            assertThat(mapper.readTree(received.data()).path("conversationId").isNull()).isTrue();
        }
    }

    /** O vendedor não vê os leads dos colegas: fica sabendo que algo mudou, mas não o quê. */
    @Test
    void mudancaDeLeadChegaATodaAEmpresaSoComOId() throws Exception {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        Session otherTenant = registerActiveTenant();

        try (SseConnection own = SseConnection.open(this, seller); SseConnection other = SseConnection.open(this, otherTenant)) {
            assertThat(own.nextEvent(Duration.ofSeconds(5))).isEqualTo(new SseEvent("ready", "ok"));
            assertThat(other.nextEvent(Duration.ofSeconds(5))).isEqualTo(new SseEvent("ready", "ok"));

            UUID lead = createLead(admin, "Lead do administrador", null);
            assertLeadUpdated(own, lead);

            api.put("/api/leads/" + lead, Map.of("name", "Lead do administrador", "source", "REFERRAL",
                    "status", "QUALIFIED"), admin.accessToken());
            assertLeadUpdated(own, lead);

            // Ganhar a oportunidade torna o lead cliente. Editar o negócio já ganho não muda o lead de novo.
            UUID won = UUID.fromString(stage(admin, "WON"));
            Map<String, Object> deal = Map.of("leadId", lead, "title", "Plano", "stageId", won, "value", 1000);
            String dealId = api.post("/api/deals", deal, admin.accessToken()).text("id");
            assertLeadUpdated(own, lead);
            api.put("/api/deals/" + dealId, deal, admin.accessToken());
            assertThat(own.nextEvent(Duration.ofMillis(800))).isNull();

            api.delete("/api/leads/" + lead, admin.accessToken());
            assertLeadUpdated(own, lead);

            assertThat(other.nextEvent(Duration.ofMillis(800))).as("evento vazou para outra empresa").isNull();
        }
    }

    @Test
    void presencaChegaSoAQuemEstaNaMesmaConversa() throws Exception {
        Session admin = registerActiveTenant();
        Session ana = createMember(admin, Role.VENDEDOR);
        Session bruno = createMember(admin, Role.ATENDENTE);
        Session otherTenant = registerActiveTenant();
        api.put("/api/settings/whatsapp", Map.of("phoneNumberId", uniqueId("pn"), "accessToken", "EAAG-presenca"),
                admin.accessToken());
        String conversation = startConversation(admin);
        String otherConversation = startConversation(admin);

        assertThat(enter(otherTenant, conversation, "aba", false).status()).isEqualTo(404);
        assertThat(enter(ana, conversation, " ", false).status()).isEqualTo(400);

        try (SseConnection anaStream = SseConnection.open(this, ana);
             SseConnection brunoStream = SseConnection.open(this, bruno);
             SseConnection adminStream = SseConnection.open(this, admin);
             SseConnection otherStream = SseConnection.open(this, otherTenant)) {
            for (SseConnection connection : List.of(anaStream, brunoStream, adminStream, otherStream)) {
                assertThat(connection.nextEvent(Duration.ofSeconds(5))).isEqualTo(new SseEvent("ready", "ok"));
            }

            assertViewers(enter(ana, conversation, "aba", false).body(), conversation, ana.userId(), false);
            // Quem entra recebe na resposta quem já estava; quem estava recebe o evento.
            JsonNode entered = enter(bruno, conversation, "aba", false).body();
            assertThat(entered.path("viewers").findValuesAsText("id"))
                    .containsExactly(ana.userId().toString(), bruno.userId().toString());
            JsonNode joined = presence(anaStream);
            assertThat(joined.path("viewers")).isEqualTo(entered.path("viewers"));
            assertThat(entered.path("version").asLong()).isGreaterThan(joined.path("version").asLong());

            // Renovar o aviso sem mudança não gera evento; o próximo que chega já é o de quem começou a digitar.
            enter(bruno, conversation, "aba", false);
            enter(bruno, conversation, "aba", true);
            assertThat(presence(anaStream).path("viewers").get(1).path("typing").asBoolean()).isTrue();

            // Trocar de conversa tira a pessoa da anterior, e o aviso de saída atrasado não a tira da nova.
            enter(bruno, otherConversation, "aba", false);
            assertViewers(presence(anaStream), conversation, ana.userId(), false);
            assertThat(leave(bruno, conversation, "aba").status()).isEqualTo(204);
            assertThat(enter(ana, otherConversation, "outra-aba", false).body().path("viewers")).hasSize(2);
            assertThat(presence(brunoStream).path("viewers")).hasSize(2);

            leave(ana, otherConversation, "outra-aba");
            assertViewers(presence(brunoStream), otherConversation, bruno.userId(), false);

            for (SseConnection connection : List.of(anaStream, brunoStream, adminStream, otherStream)) {
                assertThat(connection.nextEvent(Duration.ofMillis(300))).as("presença fora da conversa").isNull();
            }
        }
    }

    private String startConversation(Session admin) {
        UUID lead = createLead(admin, "Contato", uniquePhone());
        return api.post("/api/conversations", Map.of("leadId", lead), admin.accessToken()).text("id");
    }

    private Response enter(Session session, String conversationId, String tabId, boolean typing) {
        return api.put("/api/conversations/" + conversationId + "/presence", Map.of("tabId", tabId, "typing", typing),
                session.accessToken());
    }

    private Response leave(Session session, String conversationId, String tabId) {
        return api.delete("/api/conversations/" + conversationId + "/presence/" + tabId, session.accessToken());
    }

    private JsonNode presence(SseConnection connection) throws Exception {
        SseEvent event = connection.nextEvent(Duration.ofSeconds(5));
        assertThat(event).isNotNull();
        assertThat(event.name()).isEqualTo("conversation.presence");
        return mapper.readTree(event.data());
    }

    private void assertViewers(JsonNode presence, String conversationId, UUID onlyViewer, boolean typing) {
        assertThat(presence.path("conversationId").asText()).isEqualTo(conversationId);
        assertThat(presence.path("viewers")).hasSize(1);
        assertThat(presence.path("viewers").get(0).path("id").asText()).isEqualTo(onlyViewer.toString());
        assertThat(presence.path("viewers").get(0).path("name").asText()).isNotBlank();
        assertThat(presence.path("viewers").get(0).path("typing").asBoolean()).isEqualTo(typing);
    }

    private void assertLeadUpdated(SseConnection connection, UUID lead) throws Exception {
        SseEvent event = connection.nextEvent(Duration.ofSeconds(5));
        assertThat(event).isNotNull();
        assertThat(event.name()).isEqualTo("lead.updated");
        assertThat(mapper.readTree(event.data())).isEqualTo(mapper.valueToTree(Map.of("id", lead)));
    }

    private String stage(Session session, String type) {
        for (JsonNode stage : api.get("/api/pipeline/stages", session.accessToken()).body()) {
            if (type.equals(stage.path("type").asText())) {
                return stage.path("id").asText();
            }
        }
        throw new AssertionError("Etapa " + type + " não encontrada");
    }

    @Test
    void notificacaoEhEntregueSomenteAoDestinatario() throws Exception {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        Session otherSeller = createMember(admin, Role.VENDEDOR);
        UUID lead = createLead(admin, "Lead repassado", null);

        try (SseConnection recipient = SseConnection.open(this, seller);
             SseConnection secondTab = SseConnection.open(this, seller);
             SseConnection colleague = SseConnection.open(this, otherSeller);
             SseConnection actor = SseConnection.open(this, admin)) {
            for (SseConnection connection : List.of(recipient, secondTab, colleague, actor)) {
                assertThat(connection.nextEvent(Duration.ofSeconds(5))).isEqualTo(new SseEvent("ready", "ok"));
            }

            api.put("/api/leads/" + lead, Map.of("name", "Lead repassado", "source", "REFERRAL",
                    "ownerId", seller.userId()), admin.accessToken());

            SseEvent created = recipient.nextEvent(Duration.ofSeconds(5));
            assertThat(created).isNotNull();
            assertThat(created.name()).isEqualTo("notification.created");
            JsonNode notification = mapper.readTree(created.data());
            assertThat(notification.path("type").asText()).isEqualTo("LEAD_ASSIGNED");
            assertThat(notification.path("subject").asText()).isEqualTo("Lead repassado");
            assertThat(secondTab.nextEvent(Duration.ofSeconds(5)).name()).isEqualTo("notification.created");
            // A mudança do lead, sem conteúdo, chega a todos.
            for (SseConnection connection : List.of(secondTab, colleague, actor)) {
                assertLeadUpdated(connection, lead);
            }

            // Ler numa aba apaga o ponto do sino na outra.
            api.post("/api/notifications/" + notification.path("id").asText() + "/read", null, seller.accessToken());
            assertThat(secondTab.nextEvent(Duration.ofSeconds(5)).name()).isEqualTo("notification.read");

            assertThat(colleague.nextEvent(Duration.ofMillis(800))).as("notificação vazou para um colega").isNull();
            assertThat(actor.nextEvent(Duration.ofMillis(100))).as("notificação vazou para quem atribuiu").isNull();
        }
    }

    /** A mesma pessoa, conectada nas duas empresas ao mesmo tempo (dois navegadores). */
    @Test
    void pessoaEmDuasEmpresasSoRecebeEventosDaEmpresaDaSessao() throws Exception {
        Session companyA = registerActiveTenant();
        Session companyB = registerActiveTenant();
        Session inA = createMember(companyA, Role.VENDEDOR);
        api.post("/api/team", Map.of("name", "Ignorado", "email", inA.email(), "password", PASSWORD,
                "role", "VENDEDOR"), companyB.accessToken());
        Session inB = switchTo(login(inA.email()), companyB.tenantId());

        try (SseConnection streamA = SseConnection.open(this, inA); SseConnection streamB = SseConnection.open(this, inB)) {
            assertThat(streamA.nextEvent(Duration.ofSeconds(5))).isEqualTo(new SseEvent("ready", "ok"));
            assertThat(streamB.nextEvent(Duration.ofSeconds(5))).isEqualTo(new SseEvent("ready", "ok"));

            // Um evento para a empresa toda e um só para a pessoa.
            api.post("/api/follow-ups", Map.of("title", "Tarefa de A", "dueAt",
                    Instant.now().plus(Duration.ofDays(1)).toString()), companyA.accessToken());
            api.post("/api/leads", Map.of("name", "Lead de A", "source", "OTHER", "ownerId", inA.userId()),
                    companyA.accessToken());

            assertThat(streamA.nextEvent(Duration.ofSeconds(5)).name()).isEqualTo("follow-up.updated");
            assertThat(streamA.nextEvent(Duration.ofSeconds(5)).name()).isEqualTo("notification.created");
            assertThat(streamB.nextEvent(Duration.ofMillis(800))).as("evento de A chegou à sessão em B").isNull();
        }
    }

    record SseEvent(String name, String data) {
    }

    /** Leitor mínimo de SSE sobre o HttpClient do JDK. */
    static final class SseConnection implements AutoCloseable {

        private final BlockingQueue<SseEvent> events = new LinkedBlockingQueue<>();
        private final InputStream body;
        private final Thread reader;

        private SseConnection(InputStream body) {
            this.body = body;
            this.reader = Thread.ofVirtual().start(this::readLoop);
        }

        static SseConnection open(RealtimeIT test, Session session) throws IOException, InterruptedException {
            HttpRequest request = HttpRequest.newBuilder(test.api.uri("/api/realtime/stream"))
                    .header("Authorization", "Bearer " + session.accessToken())
                    .header("Accept", "text/event-stream")
                    .GET()
                    .build();
            HttpResponse<InputStream> response = test.api.httpClient().send(request, HttpResponse.BodyHandlers.ofInputStream());
            assertThat(response.statusCode()).isEqualTo(200);
            return new SseConnection(response.body());
        }

        SseEvent nextEvent(Duration timeout) throws InterruptedException {
            return events.poll(timeout.toMillis(), TimeUnit.MILLISECONDS);
        }

        private void readLoop() {
            try (BufferedReader lines = new BufferedReader(new InputStreamReader(body, StandardCharsets.UTF_8))) {
                String name = null;
                StringBuilder data = new StringBuilder();
                String line;
                while ((line = lines.readLine()) != null) {
                    if (line.isEmpty()) {
                        if (name != null) {
                            events.add(new SseEvent(name, data.toString()));
                        }
                        name = null;
                        data.setLength(0);
                    } else if (line.startsWith("event:")) {
                        name = line.substring("event:".length()).trim();
                    } else if (line.startsWith("data:")) {
                        data.append(line.substring("data:".length()));
                    }
                }
            } catch (IOException ignored) {
                // conexão encerrada no close()
            }
        }

        @Override
        public void close() throws IOException {
            body.close();
            reader.interrupt();
        }
    }
}
