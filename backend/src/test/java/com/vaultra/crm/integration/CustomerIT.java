package com.vaultra.crm.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.vaultra.crm.integration.support.Api.Response;
import com.vaultra.crm.integration.support.IntegrationTest;
import com.vaultra.crm.integration.support.Session;
import com.vaultra.crm.user.Role;
import org.junit.jupiter.api.Test;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pós-venda e retenção: clientes convertidos, histórico de interações, tarefas recorrentes e alertas.
 */
class CustomerIT extends IntegrationTest {

    private static final ZoneId SAO_PAULO = ZoneId.of("America/Sao_Paulo");

    @Test
    void ganharOportunidadeTransformaOLeadEmCliente() {
        Session admin = registerActiveTenant();
        UUID cliente = createLead(admin, "Cliente Ganho", null);
        UUID prospect = createLead(admin, "Ainda prospect", null);
        winDeal(admin, cliente, 7000);
        api.post("/api/deals", Map.of("title", "Aberta", "leadId", prospect, "value", 100), admin.accessToken());

        assertThat(api.get("/api/leads/" + cliente, admin.accessToken()).text("status")).isEqualTo("CUSTOMER");

        Response customers = api.get("/api/customers", admin.accessToken());
        assertThat(customers.status()).isEqualTo(200);
        assertThat(customers.body().path("totalElements").asLong()).isEqualTo(1);
        JsonNode first = customers.body().path("content").get(0);
        assertThat(first.path("name").asText()).isEqualTo("Cliente Ganho");
        assertThat(first.path("wonValue").decimalValue()).isEqualByComparingTo("7000");
        assertThat(first.path("customerSince").isNull()).isFalse();
        assertThat(first.path("lastContactAt").isNull()).isFalse();
        assertThat(first.path("daysWithoutContact").asLong()).isZero();
    }

    @Test
    void historicoJuntaInteracoesEMensagensDoWhatsApp() {
        Session admin = registerActiveTenant();
        UUID lead = createLead(admin, "Cliente Histórico", uniquePhone());
        Instant ontem = Instant.now().minus(Duration.ofDays(1));

        Response meeting = api.post("/api/leads/" + lead + "/interactions", Map.of("type", "MEETING",
                "summary", "Revisão anual da carteira", "occurredAt", ontem.toString()), admin.accessToken());
        assertThat(meeting.status()).as(meeting.toString()).isEqualTo(201);
        assertThat(meeting.body().path("author").path("id").asText()).isEqualTo(admin.userId().toString());
        insertWhatsAppMessage(admin.tenantId(), lead, "Obrigado pela reunião!", Instant.now().minus(Duration.ofHours(1)));

        Response timeline = api.get("/api/leads/" + lead + "/timeline", admin.accessToken());
        assertThat(timeline.status()).isEqualTo(200);
        assertThat(texts(timeline.body(), "source")).containsExactly("WHATSAPP", "INTERACTION");
        assertThat(timeline.body().get(0).path("summary").asText()).isEqualTo("Obrigado pela reunião!");
        assertThat(timeline.body().get(0).path("direction").asText()).isEqualTo("INBOUND");
        assertThat(timeline.body().get(1).path("type").asText()).isEqualTo("MEETING");

        Response future = api.post("/api/leads/" + lead + "/interactions", Map.of("type", "NOTE", "summary", "x",
                "occurredAt", Instant.now().plus(Duration.ofDays(2)).toString()), admin.accessToken());
        assertThat(future.status()).isEqualTo(422);
        assertThat(api.post("/api/leads/" + lead + "/interactions", Map.of("type", "NOTE", "summary", " "),
                admin.accessToken()).status()).isEqualTo(400);

        assertThat(api.delete("/api/interactions/" + meeting.text("id"), admin.accessToken()).status()).isEqualTo(204);
        assertThat(texts(api.get("/api/leads/" + lead + "/timeline", admin.accessToken()).body(), "source"))
                .containsExactly("WHATSAPP");
    }

    @Test
    void interacaoRecenteContaComoContatoNaRetencao() {
        Session admin = registerActiveTenant();
        UUID cliente = createLead(admin, "Cliente Antigo", null);
        String dealId = winDeal(admin, cliente, 100);
        backdateClosing(dealId, Duration.ofDays(90));

        assertThat(api.get("/api/customers?inactiveDays=60", admin.accessToken()).body().path("totalElements").asLong())
                .isEqualTo(1);

        api.post("/api/leads/" + cliente + "/interactions", Map.of("type", "CALL", "summary", "Check-in"),
                admin.accessToken());

        assertThat(api.get("/api/customers?inactiveDays=60", admin.accessToken()).body().path("totalElements").asLong())
                .isZero();
    }

    @Test
    void ultimoContatoEhOMesmoEmLeadsEEmClientes() {
        Session admin = registerActiveTenant();
        Instant agora = Instant.now();
        UUID cliente = createLead(admin, "Cliente", null);
        backdateClosing(winDeal(admin, cliente, 100), Duration.ofDays(20));
        Instant fechamento = agora.minus(Duration.ofDays(20));
        assertLastContact(admin, cliente, fechamento);

        registerCall(admin, cliente, agora.minus(Duration.ofDays(30)));
        assertLastContact(admin, cliente, fechamento);
        registerCall(admin, cliente, agora.minus(Duration.ofDays(10)));
        assertLastContact(admin, cliente, agora.minus(Duration.ofDays(10)));
        insertWhatsAppMessage(admin.tenantId(), cliente, "Oi", agora.minus(Duration.ofDays(5)));
        assertLastContact(admin, cliente, agora.minus(Duration.ofDays(5)));
    }

    @Test
    void listaDeLeadsOrdenaPeloUltimoContatoOuPeloCadastro() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        Instant agora = Instant.now();
        UUID semContato = createLead(admin, "Cadastrado há 8 dias, sem contato", null);
        UUID ligacao = createLead(seller, "Ligação há 12 dias", null);
        UUID mensagem = createLead(seller, "Mensagem há 3 dias", null);
        createLead(registerActiveTenant(), "De outra empresa", null);
        jdbc.sql("update leads set created_at = :at where id in (:ids)")
                .param("at", Timestamp.from(agora.minus(Duration.ofDays(40)))).param("ids", List.of(ligacao, mensagem))
                .update();
        jdbc.sql("update leads set created_at = :at where id = :id")
                .param("at", Timestamp.from(agora.minus(Duration.ofDays(8)))).param("id", semContato).update();
        registerCall(seller, ligacao, agora.minus(Duration.ofDays(12)));
        insertWhatsAppMessage(admin.tenantId(), mensagem, "Oi", agora.minus(Duration.ofDays(3)));

        Response oldestFirst = api.get("/api/leads?sort=lastContactAt,asc", admin.accessToken());
        assertThat(names(oldestFirst)).containsExactly("Ligação há 12 dias", "Cadastrado há 8 dias, sem contato",
                "Mensagem há 3 dias");
        assertThat(oldestFirst.body().path("content").get(1).path("lastContactAt").isNull()).isTrue();

        Response secondPage = api.get("/api/leads?sort=lastContactAt,desc&size=2&page=1", admin.accessToken());
        assertThat(names(secondPage)).containsExactly("Ligação há 12 dias");
        assertThat(secondPage.body().path("totalElements").asLong()).isEqualTo(3);

        assertThat(names(api.get("/api/leads?sort=lastContactAt,desc&search=dias&searchInterest=true",
                seller.accessToken()))).containsExactly("Mensagem há 3 dias", "Ligação há 12 dias");
    }

    @Test
    void tarefaRecorrenteGeraAProximaOcorrenciaUmaVezSo() {
        Session admin = registerActiveTenant();
        UUID cliente = createLead(admin, "Cliente Revisão", null);
        Instant vencimento = Instant.now().plus(Duration.ofHours(2));

        Response review = api.post("/api/follow-ups", Map.of("title", "Revisão trimestral", "dueAt", vencimento.toString(),
                "leadId", cliente, "kind", "REVIEW", "recurrence", "QUARTERLY"), admin.accessToken());
        assertThat(review.status()).as(review.toString()).isEqualTo(201);
        assertThat(review.text("kind")).isEqualTo("REVIEW");
        assertThat(review.text("recurrence")).isEqualTo("QUARTERLY");
        String id = review.text("id");

        api.patch("/api/follow-ups/" + id + "/complete", null, admin.accessToken());
        api.patch("/api/follow-ups/" + id + "/reopen", null, admin.accessToken());
        api.patch("/api/follow-ups/" + id + "/complete", null, admin.accessToken());

        JsonNode all = api.get("/api/follow-ups?filter=ALL&leadId=" + cliente, admin.accessToken()).body();
        assertThat(all.size()).isEqualTo(2);
        JsonNode next = api.get("/api/follow-ups?filter=PENDING&leadId=" + cliente, admin.accessToken()).body().get(0);
        assertThat(next.path("title").asText()).isEqualTo("Revisão trimestral");
        assertThat(next.path("kind").asText()).isEqualTo("REVIEW");
        assertThat(next.path("recurrence").asText()).isEqualTo("QUARTERLY");
        Instant esperado = vencimento.atZone(SAO_PAULO).plusMonths(3).toInstant();
        assertThat(Instant.parse(next.path("dueAt").asText())).isCloseTo(esperado, within());
    }

    @Test
    void resumoTrazIndicadoresEPrazosProximos() {
        Session admin = registerActiveTenant();
        UUID recente = createLead(admin, "Cliente Recente", null);
        UUID esquecido = createLead(admin, "Cliente Esquecido", null);
        UUID prospect = createLead(admin, "Prospect", null);
        winDeal(admin, recente, 100);
        backdateClosing(winDeal(admin, esquecido, 200), Duration.ofDays(120));
        createFollowUp(admin, "Renovação atrasada", Instant.now().minus(Duration.ofDays(2)), esquecido, "RENEWAL");
        createFollowUp(admin, "Revisão semana que vem", Instant.now().plus(Duration.ofDays(7)), recente, "REVIEW");
        createFollowUp(admin, "Revisão distante", Instant.now().plus(Duration.ofDays(90)), recente, "REVIEW");
        createFollowUp(admin, "Tarefa de prospect", Instant.now().minus(Duration.ofDays(1)), prospect, "FOLLOW_UP");

        Response summary = api.get("/api/customers/summary?inactiveDays=60&dueSoonDays=30", admin.accessToken());

        assertThat(summary.status()).isEqualTo(200);
        JsonNode body = summary.body();
        assertThat(body.path("totalCustomers").asLong()).isEqualTo(2);
        assertThat(body.path("withoutContact").asLong()).isEqualTo(1);
        assertThat(body.path("overdueTasks").asLong()).isEqualTo(1);
        assertThat(body.path("dueSoonTasks").asLong()).isEqualTo(1);
        assertThat(texts(body.path("upcoming"), "title")).containsExactly("Renovação atrasada", "Revisão semana que vem");
        assertThat(body.path("upcoming").get(0).path("overdue").asBoolean()).isTrue();

        Response byLastContact = api.get("/api/customers", admin.accessToken());
        JsonNode first = byLastContact.body().path("content").get(0);
        assertThat(first.path("name").asText()).isEqualTo("Cliente Esquecido");
        assertThat(first.path("daysWithoutContact").asLong()).isGreaterThanOrEqualTo(119);
        assertThat(first.path("nextTask").path("title").asText()).isEqualTo("Renovação atrasada");
        assertThat(first.path("overdueTasks").asLong()).isEqualTo(1);

        assertThat(api.get("/api/customers/summary?inactiveDays=0", admin.accessToken()).status()).isEqualTo(400);
    }

    @Test
    void vendedorVeSoOsPropriosClientesEEmpresasNaoSeMisturam() {
        Session admin = registerActiveTenant();
        Session vendedor = createMember(admin, Role.VENDEDOR);
        winDeal(admin, createLead(admin, "Cliente do admin", null), 100);
        winDeal(vendedor, createLead(vendedor, "Cliente do vendedor", null), 100);
        Session outraEmpresa = registerActiveTenant();
        UUID leadDeOutra = createLead(outraEmpresa, "Cliente de outra empresa", null);
        winDeal(outraEmpresa, leadDeOutra, 100);

        assertThat(names(api.get("/api/customers", vendedor.accessToken()))).containsExactly("Cliente do vendedor");
        assertThat(names(api.get("/api/customers", admin.accessToken())))
                .containsExactlyInAnyOrder("Cliente do admin", "Cliente do vendedor");
        assertThat(api.get("/api/leads/" + leadDeOutra + "/timeline", admin.accessToken()).status()).isEqualTo(404);
        assertThat(api.post("/api/leads/" + leadDeOutra + "/interactions", Map.of("type", "NOTE", "summary", "x"),
                admin.accessToken()).status()).isEqualTo(404);
    }

    // ---------------------------------------------------------------- apoio

    private void assertLastContact(Session session, UUID leadId, Instant expected) {
        JsonNode customer = api.get("/api/customers", session.accessToken()).body().path("content").get(0);
        JsonNode listed = api.get("/api/leads", session.accessToken()).body().path("content").get(0);
        JsonNode lead = api.get("/api/leads/" + leadId, session.accessToken()).body();

        assertThat(Instant.parse(lead.path("lastContactAt").asText())).isCloseTo(expected, within());
        assertThat(listed.path("lastContactAt")).isEqualTo(lead.path("lastContactAt"));
        assertThat(customer.path("lastContactAt")).isEqualTo(lead.path("lastContactAt"));
    }

    private void registerCall(Session session, UUID leadId, Instant at) {
        Response response = api.post("/api/leads/" + leadId + "/interactions", Map.of("type", "CALL", "summary", "Ligação",
                "occurredAt", at.toString()), session.accessToken());
        assertThat(response.status()).as(response.toString()).isEqualTo(201);
    }

    /** Cria uma oportunidade já na etapa "Fechado Ganho" e devolve o id. */
    private String winDeal(Session session, UUID leadId, int value) {
        JsonNode stages = api.get("/api/pipeline/stages", session.accessToken()).body();
        Response deal = api.post("/api/deals", Map.of("title", "Contrato", "leadId", leadId, "value", value,
                "stageId", stages.get(3).path("id").asText()), session.accessToken());
        assertThat(deal.status()).as(deal.toString()).isEqualTo(201);
        return deal.text("id");
    }

    private void backdateClosing(String dealId, Duration ago) {
        jdbc.sql("update deals set closed_at = :closedAt where id = :id")
                .param("closedAt", Timestamp.from(Instant.now().minus(ago)))
                .param("id", UUID.fromString(dealId))
                .update();
    }

    private void createFollowUp(Session session, String title, Instant dueAt, UUID leadId, String kind) {
        Response response = api.post("/api/follow-ups", Map.of("title", title, "dueAt", dueAt.toString(),
                "leadId", leadId, "kind", kind), session.accessToken());
        assertThat(response.status()).as(response.toString()).isEqualTo(201);
    }

    /** Conversa do WhatsApp vinculada ao lead com uma mensagem recebida (sem passar pelo webhook). */
    private void insertWhatsAppMessage(UUID tenantId, UUID leadId, String body, Instant at) {
        UUID conversationId = UUID.randomUUID();
        Timestamp when = Timestamp.from(at);
        jdbc.sql("""
                        insert into conversations (id, tenant_id, lead_id, contact_wa_id, status, last_message_at,
                                                   last_inbound_at, created_at, updated_at)
                        values (:id, :tenant, :lead, :wa, 'OPEN', :at, :at, :at, :at)
                        """)
                .param("id", conversationId)
                .param("tenant", tenantId)
                .param("lead", leadId)
                .param("wa", uniquePhone())
                .param("at", when)
                .update();
        jdbc.sql("""
                        insert into messages (id, tenant_id, conversation_id, direction, type, body, status, occurred_at,
                                              created_at, updated_at)
                        values (:id, :tenant, :conversation, 'INBOUND', 'TEXT', :body, 'RECEIVED', :at, :at, :at)
                        """)
                .param("id", UUID.randomUUID())
                .param("tenant", tenantId)
                .param("conversation", conversationId)
                .param("body", body)
                .param("at", when)
                .update();
    }

    private static org.assertj.core.data.TemporalUnitOffset within() {
        return org.assertj.core.api.Assertions.within(1, java.time.temporal.ChronoUnit.SECONDS);
    }

    private static List<String> names(Response response) {
        return texts(response.body().path("content"), "name");
    }

    private static List<String> texts(JsonNode array, String field) {
        List<String> values = new ArrayList<>();
        array.forEach(node -> values.add(node.path(field).asText()));
        return values;
    }
}
