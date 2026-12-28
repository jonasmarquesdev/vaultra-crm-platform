package com.vaultra.crm.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.vaultra.crm.followup.FollowUpReminders;
import com.vaultra.crm.integration.support.Api.Response;
import com.vaultra.crm.integration.support.FakeWhatsAppCloudApi;
import com.vaultra.crm.integration.support.IntegrationTest;
import com.vaultra.crm.integration.support.Session;
import com.vaultra.crm.notification.NotificationService;
import com.vaultra.crm.user.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Notificações do sino: quais fatos avisam, quem recebe (o responsável ou, sem ele, os administradores) e a leitura.
 * A entrega em tempo real está em {@link RealtimeIT}.
 */
class NotificationIT extends IntegrationTest {

    @Autowired
    private FollowUpReminders reminders;

    @Autowired
    private NotificationService notificationService;

    @Test
    void notificacoesExigemAutenticacao() {
        assertThat(api.get("/api/notifications", null).status()).isEqualTo(401);
        assertThat(api.get("/api/notifications/unread-count", null).status()).isEqualTo(401);
    }

    // ---------------------------------------------------------------- leads e atendimento

    @Test
    void contatoNovoNoWhatsAppAvisaSoOsAdministradoresEUmaVez() {
        Session admin = registerActiveTenant();
        Session otherAdmin = createMember(admin, Role.ADMIN_EMPRESA);
        Session seller = createMember(admin, Role.VENDEDOR);
        String phoneNumberId = configureChannel(admin, "pn");
        String waId = uniquePhone();

        receiveMessage(phoneNumberId, waId, "Carlos Novo", "Olá, quero uma consultoria");
        receiveMessage(phoneNumberId, waId, "Carlos Novo", "Alguém aí?");

        JsonNode notification = onlyNotification(admin);
        assertThat(notification.path("type").asText()).isEqualTo("LEAD_CREATED");
        assertThat(notification.path("subject").asText()).isEqualTo("Carlos Novo");
        assertThat(notification.path("detail").asText()).isEqualTo("Olá, quero uma consultoria");
        assertThat(notification.path("leadId").isNull()).isFalse();
        assertThat(notification.path("conversationId").isNull()).isFalse();
        assertThat(notification.path("read").asBoolean()).isFalse();
        assertThat(types(otherAdmin)).containsExactly("LEAD_CREATED");
        assertThat(types(seller)).isEmpty();
    }

    @Test
    void primeiraMensagemDeUmLeadAvisaOResponsavelPorEle() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        String phoneNumberId = configureChannel(admin, "pn");
        String waId = uniquePhone();
        createLead(seller, "Cliente da Vendedora", "+" + waId);

        receiveMessage(phoneNumberId, waId, "Apelido", "Oi");

        JsonNode notification = onlyNotification(seller);
        assertThat(notification.path("type").asText()).isEqualTo("CONVERSATION_STARTED");
        assertThat(notification.path("subject").asText()).isEqualTo("Cliente da Vendedora");
        assertThat(types(admin)).isEmpty();
    }

    @Test
    void responsavelDesativadoPassaOAvisoParaOsAdministradores() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        String phoneNumberId = configureChannel(admin, "pn");
        String waId = uniquePhone();
        createLead(seller, "Cliente órfão", "+" + waId);
        api.patch("/api/team/" + seller.userId(), Map.of("active", false), admin.accessToken());

        receiveMessage(phoneNumberId, waId, "Apelido", "Oi");

        assertThat(types(admin)).containsExactly("CONVERSATION_STARTED");
    }

    @Test
    void atribuirLeadAvisaSoQuemRecebeu() {
        Session admin = registerActiveTenant();
        Session first = createMember(admin, Role.VENDEDOR);
        Session second = createMember(admin, Role.VENDEDOR);
        UUID lead = createLead(admin, "Lead repassado", null);

        updateLead(admin, lead, "Lead repassado", first.userId());
        updateLead(admin, lead, "Lead repassado e editado", first.userId());
        assertThat(types(first)).containsExactly("LEAD_ASSIGNED");
        assertThat(onlyNotification(first).path("leadId").asText()).isEqualTo(lead.toString());

        updateLead(admin, lead, "Lead repassado", second.userId());
        assertThat(types(first)).hasSize(1);
        assertThat(types(second)).containsExactly("LEAD_ASSIGNED");

        // Quem cria ou assume o próprio lead não é avisado da própria ação.
        createLead(second, "Lead da própria pessoa", null);
        assertThat(types(second)).hasSize(1);
        assertThat(types(admin)).isEmpty();
    }

    @Test
    void cadastrarLeadJaAtribuidoAvisaOResponsavel() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);

        api.post("/api/leads", Map.of("name", "Indicação", "source", "REFERRAL", "ownerId", seller.userId()),
                admin.accessToken());

        assertThat(types(seller)).containsExactly("LEAD_ASSIGNED");
    }

    @Test
    void mensagemRecusadaDepoisDoEnvioAvisaOResponsavel() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        String phoneNumberId = configureChannel(admin, "pn");
        String waId = uniquePhone();
        createLead(seller, "Cliente", "+" + waId);
        receiveMessage(phoneNumberId, waId, "Cliente", "Oi");
        sendMessage(seller, conversationId(seller), "Segue a proposta");
        String wamid = jdbc.sql("select external_id from messages where tenant_id = :t and direction = 'OUTBOUND'")
                .param("t", admin.tenantId()).query(String.class).single();

        receiveStatus(phoneNumberId, wamid, "failed");
        receiveStatus(phoneNumberId, wamid, "failed");

        // A falha chega depois, quando a tela de quem enviou pode já estar fechada: avisa mesmo sendo a mesma pessoa.
        assertThat(types(seller)).containsExactlyInAnyOrder("CONVERSATION_STARTED", "MESSAGE_FAILED");
        assertThat(ofType(seller, "MESSAGE_FAILED").path("detail").asText()).isEqualTo("Segue a proposta");
        assertThat(types(admin)).isEmpty();
    }

    @Test
    void falhaImediataNaoAvisaQuemEnviou() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        String phoneNumberId = configureChannel(admin, FakeWhatsAppCloudApi.FAILING_PREFIX);
        String waId = uniquePhone();
        createLead(seller, "Cliente", "+" + waId);
        receiveMessage(phoneNumberId, waId, "Cliente", "Oi");
        String conversation = conversationId(seller);

        sendMessage(seller, conversation, "Enviada pela responsável");
        assertThat(types(seller)).containsExactly("CONVERSATION_STARTED");

        sendMessage(admin, conversation, "Enviada por outra pessoa");
        assertThat(types(seller)).containsExactlyInAnyOrder("CONVERSATION_STARTED", "MESSAGE_FAILED");
    }

    @Test
    void passarAConversaAvisaSoQuemRecebeu() {
        Session admin = registerActiveTenant();
        Session first = createMember(admin, Role.VENDEDOR);
        Session second = createMember(admin, Role.VENDEDOR);
        String phoneNumberId = configureChannel(admin, "pn");
        String waId = uniquePhone();
        createLead(first, "Cliente", "+" + waId);
        receiveMessage(phoneNumberId, waId, "Cliente", "Oi, tudo bem?");
        String conversation = conversationId(admin);

        assign(admin, conversation, second.userId());
        assign(admin, conversation, second.userId());

        // Um aviso só, que abre a conversa: o do lead seria repetido.
        JsonNode notification = onlyNotification(second);
        assertThat(notification.path("type").asText()).isEqualTo("CONVERSATION_ASSIGNED");
        assertThat(notification.path("subject").asText()).isEqualTo("Cliente");
        assertThat(notification.path("detail").asText()).isEqualTo("Oi, tudo bem?");
        assertThat(notification.path("conversationId").asText()).isEqualTo(conversation);
        assertThat(types(first)).containsExactly("CONVERSATION_STARTED");

        assign(admin, conversation, admin.userId());
        assertThat(types(admin)).isEmpty();
    }

    @Test
    void quemAssumeRespondendoPassaAReceberOsAvisosDaConversa() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        String phoneNumberId = configureChannel(admin, "pn");
        receiveMessage(phoneNumberId, uniquePhone(), "Contato novo", "Oi");

        sendMessage(seller, conversationId(seller), "Olá! Como posso ajudar?");
        assertThat(types(seller)).as("ninguém é avisado do que fez").isEmpty();
        String wamid = jdbc.sql("select external_id from messages where tenant_id = :t and direction = 'OUTBOUND'")
                .param("t", admin.tenantId()).query(String.class).single();
        receiveStatus(phoneNumberId, wamid, "failed");

        assertThat(types(seller)).containsExactly("MESSAGE_FAILED");
        assertThat(types(admin)).containsExactly("LEAD_CREATED");
    }

    // ---------------------------------------------------------------- gestão

    @Test
    void negocioGanhoAvisaOsOutrosAdministradoresUmaVez() {
        Session admin = registerActiveTenant();
        Session otherAdmin = createMember(admin, Role.ADMIN_EMPRESA);
        Session seller = createMember(admin, Role.VENDEDOR);
        UUID lead = createLead(seller, "Fernanda Albuquerque", null);
        String deal = createDeal(seller, lead, "Previdência", stage(admin, "OPEN"));
        assertThat(types(admin)).isEmpty();

        moveDeal(seller, deal, stage(admin, "WON"));
        moveDeal(seller, deal, stage(admin, "WON"));

        JsonNode notification = onlyNotification(admin);
        assertThat(notification.path("type").asText()).isEqualTo("DEAL_WON");
        assertThat(notification.path("subject").asText()).isEqualTo("Fernanda Albuquerque");
        assertThat(notification.path("detail").asText()).isEqualTo("Previdência");
        assertThat(notification.path("amount").decimalValue()).isEqualByComparingTo("48000");
        assertThat(notification.path("dealId").asText()).isEqualTo(deal);
        assertThat(types(seller)).isEmpty();

        // Ganho pelo próprio administrador, já criado na etapa final: avisa só o outro.
        createDeal(admin, createLead(admin, "Outro cliente", null), "Seguro", stage(admin, "WON"));
        assertThat(types(admin)).hasSize(1);
        assertThat(types(otherAdmin)).containsExactly("DEAL_WON", "DEAL_WON");
    }

    @Test
    void quemSaiDaEquipeAvisaSoOsAdministradoresQueFicam() {
        Session admin = registerActiveTenant();
        Session otherAdmin = createMember(admin, Role.ADMIN_EMPRESA);
        Session seller = createMember(admin, Role.VENDEDOR);
        Session attendant = createMember(admin, Role.ATENDENTE);

        assertThat(leaveTeam(seller).status()).isEqualTo(204);

        JsonNode notification = onlyNotification(admin);
        assertThat(notification.path("type").asText()).isEqualTo("MEMBER_LEFT");
        assertThat(notification.path("subject").asText()).isEqualTo("Membro VENDEDOR");
        assertThat(types(otherAdmin)).containsExactly("MEMBER_LEFT");
        assertThat(types(attendant)).isEmpty();

        // Desativar é decisão de um administrador, e a recusa ao único administrador não é uma saída: não avisam.
        api.patch("/api/team/" + attendant.userId(), Map.of("active", false), admin.accessToken());
        assertThat(leaveTeam(otherAdmin).status()).isEqualTo(204);
        assertThat(leaveTeam(admin).status()).isEqualTo(409);
        assertThat(subjects(admin)).containsExactly("Membro ADMIN_EMPRESA", "Membro VENDEDOR");
        assertThat(types(otherAdmin)).as("quem sai não é avisado da própria saída").hasSize(1);
    }

    @Test
    void cobrancaRecusadaAvisaOsAdministradoresUmaVez() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        String customerId = uniqueId("cus_");
        jdbc.sql("update tenants set stripe_customer_id = :customer where id = :id")
                .param("customer", customerId).param("id", admin.tenantId()).update();

        // O Stripe manda os dois eventos para a mesma cobrança recusada.
        Map<String, Object> pastDue = Map.of("id", uniqueId("sub_"), "object", "subscription", "customer", customerId,
                "status", "past_due", "items", Map.of("object", "list", "data", List.of(Map.of("id", uniqueId("si_"),
                        "object", "subscription_item", "quantity", 10, "current_period_end", 1798761600L))));
        assertThat(sendStripeEvent("invoice.payment_failed",
                Map.of("id", uniqueId("in_"), "object", "invoice", "customer", customerId)).status()).isEqualTo(200);
        assertThat(sendStripeEvent("customer.subscription.updated", pastDue).status()).isEqualTo(200);

        assertThat(types(admin)).containsExactly("PAYMENT_FAILED");
        assertThat(types(seller)).isEmpty();
    }

    // ---------------------------------------------------------------- tarefas no prazo

    @Test
    void tarefaNoPrazoAvisaOResponsavelUmaVez() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        UUID lead = createLead(seller, "Ana Souza", null);
        Instant dueAt = Instant.now().minus(Duration.ofMinutes(5)).truncatedTo(ChronoUnit.SECONDS);
        createFollowUp(admin, "Ligar para a Ana", dueAt, seller.userId(), lead);
        createFollowUp(admin, "Só amanhã", Instant.now().plus(Duration.ofDays(1)), seller.userId(), null);

        reminders.remindDue();
        reminders.remindDue();

        JsonNode notification = onlyNotification(seller);
        assertThat(notification.path("type").asText()).isEqualTo("FOLLOW_UP_DUE");
        assertThat(notification.path("subject").asText()).isEqualTo("Ligar para a Ana");
        assertThat(notification.path("detail").asText()).isEqualTo("Ana Souza");
        assertThat(Instant.parse(notification.path("occurredAt").asText())).isEqualTo(dueAt);
        assertThat(types(admin)).isEmpty();
    }

    @Test
    void tarefaConcluidaNaoAvisaEReagendadaAvisaDeNovo() {
        Session admin = registerActiveTenant();
        String done = createFollowUp(admin, "Concluída", Instant.now().plus(Duration.ofDays(1)), null, null);
        api.patch("/api/follow-ups/" + done + "/complete", null, admin.accessToken());
        updateFollowUp(admin, done, "Concluída", Instant.now().minusSeconds(60));
        String pending = createFollowUp(admin, "Pendente", Instant.now().minusSeconds(120), null, null);

        reminders.remindDue();
        assertThat(types(admin)).hasSize(1);

        updateFollowUp(admin, pending, "Pendente", Instant.now().minusSeconds(60));
        reminders.remindDue();
        assertThat(subjects(admin)).containsExactly("Pendente", "Pendente");
    }

    @Test
    void verificacaoAgendadaAcompanhaMudancasEOProximoPrazo() throws InterruptedException {
        Session admin = registerActiveTenant();
        String task = createFollowUp(admin, "Adiantada", Instant.now().plus(Duration.ofDays(1)), null, null);
        reminders.remindDue();
        assertThat(types(admin)).isEmpty();

        // Adiantar a tarefa rearma a verificação, que sem isso só olharia o banco no prazo antigo.
        updateFollowUp(admin, task, "Adiantada", Instant.now().minusSeconds(1));
        reminders.checkWhenDue();
        assertThat(subjects(admin)).containsExactly("Adiantada");

        createFollowUp(admin, "Daqui a pouco", Instant.now().plusMillis(1500), null, null);
        reminders.checkWhenDue();
        assertThat(subjects(admin)).hasSize(1);
        Thread.sleep(1600);
        reminders.checkWhenDue();
        assertThat(subjects(admin)).containsExactly("Daqui a pouco", "Adiantada");
    }

    // ---------------------------------------------------------------- leitura

    @Test
    void marcaUmaETodasComoLidasSoDaPropriaPessoa() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        Session otherSeller = createMember(admin, Role.VENDEDOR);
        for (int i = 0; i < 3; i++) {
            updateLead(admin, createLead(admin, "Lead " + i, null), "Lead " + i, seller.userId());
        }
        updateLead(admin, createLead(admin, "Lead da outra", null), "Lead da outra", otherSeller.userId());
        assertThat(unread(seller)).isEqualTo(3);
        String id = notifications(seller).get(0).path("id").asText();

        assertThat(api.post("/api/notifications/" + id + "/read", null, admin.accessToken()).status()).isEqualTo(404);
        assertThat(api.post("/api/notifications/" + id + "/read", null, otherSeller.accessToken()).status())
                .isEqualTo(404);
        assertThat(unread(seller)).isEqualTo(3);

        assertThat(api.post("/api/notifications/" + id + "/read", null, seller.accessToken()).status()).isEqualTo(204);
        assertThat(unread(seller)).isEqualTo(2);
        assertThat(notifications(seller).get(0).path("read").asBoolean()).isTrue();

        assertThat(api.post("/api/notifications/read-all", null, seller.accessToken()).status()).isEqualTo(204);
        assertThat(unread(seller)).isZero();
        assertThat(unread(otherSeller)).isEqualTo(1);
    }

    @Test
    void listaVemPaginadaDaMaisRecenteParaAMaisAntiga() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        for (int i = 0; i < 3; i++) {
            updateLead(admin, createLead(admin, "Lead " + i, null), "Lead " + i, seller.userId());
        }

        JsonNode firstPage = api.get("/api/notifications?size=2", seller.accessToken()).body();
        assertThat(firstPage.path("totalElements").asInt()).isEqualTo(3);
        assertThat(firstPage.path("content")).extracting(item -> item.path("subject").asText())
                .containsExactly("Lead 2", "Lead 1");
        assertThat(api.get("/api/notifications?size=2&page=1", seller.accessToken()).body().path("content"))
                .extracting(item -> item.path("subject").asText()).containsExactly("Lead 0");
    }

    @Test
    void excluirOLeadLevaANotificacaoJunto() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        UUID lead = createLead(admin, "Temporário", null);
        updateLead(admin, lead, "Temporário", seller.userId());
        assertThat(types(seller)).hasSize(1);

        assertThat(api.delete("/api/leads/" + lead, admin.accessToken()).status()).isEqualTo(204);

        assertThat(types(seller)).isEmpty();
        assertThat(unread(seller)).isZero();
    }

    @Test
    void limpezaRemoveNotificacoesComMaisDe90DiasDeTodasAsEmpresas() {
        List<Session> sellers = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            Session admin = registerActiveTenant();
            Session seller = createMember(admin, Role.VENDEDOR);
            updateLead(admin, createLead(admin, "Antigo", null), "Antigo", seller.userId());
            jdbc.sql("update notifications set created_at = now() - interval '91 days' where recipient_id = :id")
                    .param("id", seller.userId()).update();
            updateLead(admin, createLead(admin, "Recente", null), "Recente", seller.userId());
            jdbc.sql("update notifications set created_at = now() - interval '89 days' "
                    + "where recipient_id = :id and subject = 'Recente'").param("id", seller.userId()).update();
            sellers.add(seller);
        }

        notificationService.purgeOld();

        assertThat(sellers).allSatisfy(seller -> assertThat(subjects(seller)).containsExactly("Recente"));
    }

    // ---------------------------------------------------------------- auxiliares

    private Response leaveTeam(Session session) {
        return api.post("/api/auth/leave-team", Map.of("refreshToken", session.refreshToken()), null);
    }

    private JsonNode notifications(Session session) {
        Response response = api.get("/api/notifications", session.accessToken());
        assertThat(response.status()).as(response.toString()).isEqualTo(200);
        return response.body().path("content");
    }

    private JsonNode onlyNotification(Session session) {
        JsonNode notifications = notifications(session);
        assertThat(notifications).hasSize(1);
        return notifications.get(0);
    }

    private JsonNode ofType(Session session, String type) {
        for (JsonNode notification : notifications(session)) {
            if (type.equals(notification.path("type").asText())) {
                return notification;
            }
        }
        throw new AssertionError("Sem notificação do tipo " + type);
    }

    private List<String> types(Session session) {
        return values(session, "type");
    }

    private List<String> subjects(Session session) {
        return values(session, "subject");
    }

    private List<String> values(Session session, String field) {
        List<String> values = new ArrayList<>();
        notifications(session).forEach(notification -> values.add(notification.path(field).asText()));
        return values;
    }

    private long unread(Session session) {
        return api.get("/api/notifications/unread-count", session.accessToken()).body().path("unread").asLong(-1);
    }

    private void updateLead(Session session, UUID leadId, String name, UUID ownerId) {
        Response response = api.put("/api/leads/" + leadId,
                Map.of("name", name, "source", "REFERRAL", "ownerId", ownerId), session.accessToken());
        assertThat(response.status()).as(response.toString()).isEqualTo(200);
    }

    private String stage(Session session, String type) {
        for (JsonNode stage : api.get("/api/pipeline/stages", session.accessToken()).body()) {
            if (type.equals(stage.path("type").asText())) {
                return stage.path("id").asText();
            }
        }
        throw new AssertionError("Sem etapa " + type);
    }

    private String createDeal(Session session, UUID leadId, String title, String stageId) {
        Response response = api.post("/api/deals",
                Map.of("title", title, "leadId", leadId, "value", 48000, "stageId", stageId), session.accessToken());
        assertThat(response.status()).as(response.toString()).isEqualTo(201);
        return response.text("id");
    }

    private void moveDeal(Session session, String dealId, String stageId) {
        Response response = api.patch("/api/deals/" + dealId + "/stage", Map.of("stageId", stageId),
                session.accessToken());
        assertThat(response.status()).as(response.toString()).isEqualTo(200);
    }

    private String createFollowUp(Session session, String title, Instant dueAt, UUID assigneeId, UUID leadId) {
        Map<String, Object> body = new HashMap<>(Map.of("title", title, "dueAt", dueAt.toString()));
        body.put("assigneeId", assigneeId);
        body.put("leadId", leadId);
        Response response = api.post("/api/follow-ups", body, session.accessToken());
        assertThat(response.status()).as(response.toString()).isEqualTo(201);
        return response.text("id");
    }

    private void updateFollowUp(Session session, String id, String title, Instant dueAt) {
        Response response = api.put("/api/follow-ups/" + id, Map.of("title", title, "dueAt", dueAt.toString()),
                session.accessToken());
        assertThat(response.status()).as(response.toString()).isEqualTo(200);
    }

    private String configureChannel(Session admin, String prefix) {
        String phoneNumberId = uniqueId(prefix);
        Response response = api.put("/api/settings/whatsapp",
                Map.of("phoneNumberId", phoneNumberId, "accessToken", "EAAG-sino"), admin.accessToken());
        assertThat(response.status()).as(response.toString()).isEqualTo(200);
        return phoneNumberId;
    }

    private String conversationId(Session session) {
        return api.get("/api/conversations", session.accessToken()).body().path("content").get(0).path("id").asText();
    }

    private void sendMessage(Session session, String conversationId, String text) {
        Response response = api.post("/api/conversations/" + conversationId + "/messages",
                Map.of("type", "TEXT", "body", text), session.accessToken());
        assertThat(response.status()).as(response.toString()).isEqualTo(201);
    }

    private void assign(Session admin, String conversationId, UUID assigneeId) {
        Response response = api.put("/api/conversations/" + conversationId + "/assignee",
                Map.of("assigneeId", assigneeId), admin.accessToken());
        assertThat(response.status()).as(response.toString()).isEqualTo(200);
    }

    private void receiveMessage(String phoneNumberId, String waId, String contactName, String text) {
        sendWebhook(phoneNumberId, Map.of(
                "contacts", List.of(Map.of("wa_id", waId, "profile", Map.of("name", contactName))),
                "messages", List.of(Map.of("from", waId, "id", uniqueId("wamid."),
                        "timestamp", String.valueOf(Instant.now().getEpochSecond()),
                        "type", "text", "text", Map.of("body", text)))));
    }

    private void receiveStatus(String phoneNumberId, String wamid, String status) {
        sendWebhook(phoneNumberId, Map.of("statuses", List.of(Map.of("id", wamid, "status", status,
                "timestamp", String.valueOf(Instant.now().getEpochSecond()),
                "errors", List.of(Map.of("code", 131026, "title", "Message undeliverable"))))));
    }

    private void sendWebhook(String phoneNumberId, Map<String, Object> content) {
        Map<String, Object> value = new HashMap<>(content);
        value.put("messaging_product", "whatsapp");
        value.put("metadata", Map.of("display_phone_number", "5511", "phone_number_id", phoneNumberId));
        Response response = sendWhatsAppWebhook(toJson(Map.of("object", "whatsapp_business_account", "entry",
                List.of(Map.of("id", "WABA", "changes", List.of(Map.of("field", "messages", "value", value)))))));
        assertThat(response.status()).as(response.toString()).isEqualTo(200);
    }
}
