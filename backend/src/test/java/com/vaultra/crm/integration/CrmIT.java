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
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Fluxo comercial: leads, funil de vendas, follow-ups e dashboard.
 */
class CrmIT extends IntegrationTest {

    private static final ZoneId SAO_PAULO = ZoneId.of("America/Sao_Paulo");

    @Test
    void crudDeLeadsComTelefoneNormalizadoEBusca() {
        Session admin = registerActiveTenant();

        Response created = api.post("/api/leads", Map.of("name", "João Cliente", "phone", "+55 (11) 98888-7777",
                "email", "joao@cliente.com", "source", "REFERRAL"), admin.accessToken());
        assertThat(created.status()).isEqualTo(201);
        assertThat(created.text("phone")).isEqualTo("5511988887777");
        assertThat(created.text("status")).isEqualTo("NEW");
        assertThat(created.body().path("owner").path("id").asText()).isEqualTo(admin.userId().toString());
        String leadId = created.text("id");
        createLead(admin, "Maria Outra", null);

        Response byName = api.get("/api/leads?search=joao", admin.accessToken());
        assertThat(byName.body().path("totalElements").asLong()).isEqualTo(1);
        Response byPhone = api.get("/api/leads?search=98888", admin.accessToken());
        assertThat(byPhone.body().path("content").get(0).path("id").asText()).isEqualTo(leadId);

        Response updated = api.put("/api/leads/" + leadId, Map.of("name", "João Cliente", "phone", "11988887777",
                "source", "REFERRAL", "status", "QUALIFIED", "notes", "Quer diagnóstico"), admin.accessToken());
        assertThat(updated.text("status")).isEqualTo("QUALIFIED");
        assertThat(api.get("/api/leads?status=QUALIFIED", admin.accessToken()).body().path("totalElements").asLong())
                .isEqualTo(1);

        assertThat(api.delete("/api/leads/" + leadId, admin.accessToken()).status()).isEqualTo(204);
        assertThat(api.get("/api/leads/" + leadId, admin.accessToken()).status()).isEqualTo(404);
    }

    @Test
    void profissaoECidadeDoLeadSaoOpcionaisEACidadePedeOEstado() {
        Session admin = registerActiveTenant();

        Response created = api.post("/api/leads", Map.of("name", "Patrícia Lemos", "source", "WHATSAPP",
                "occupation", " Arquiteta ", "city", " Recife ", "state", "PE"), admin.accessToken());
        assertThat(created.status()).as(created.toString()).isEqualTo(201);
        assertThat(created.text("occupation")).isEqualTo("Arquiteta");
        assertThat(created.text("city")).isEqualTo("Recife");
        assertThat(created.text("state")).isEqualTo("PE");

        String path = "/api/leads/" + created.text("id");
        assertThat(api.put(path, Map.of("name", "Patrícia Lemos", "source", "WHATSAPP", "city", "Recife"),
                admin.accessToken()).text("code")).isEqualTo("INCOMPLETE_LOCATION");
        assertThat(api.put(path, Map.of("name", "Patrícia Lemos", "source", "WHATSAPP", "city", "Recife", "state", "XX"),
                admin.accessToken()).status()).isEqualTo(400);
        assertThat(api.get(path, admin.accessToken()).text("occupation")).isEqualTo("Arquiteta");

        Response cleared = api.put(path, Map.of("name", "Patrícia Lemos", "source", "WHATSAPP", "occupation", " "),
                admin.accessToken());
        assertThat(cleared.status()).isEqualTo(200);
        assertThat(cleared.body().path("occupation").isNull()).isTrue();
        assertThat(cleared.body().path("city").isNull()).isTrue();
        assertThat(cleared.body().path("state").isNull()).isTrue();
    }

    @Test
    void listagemDeLeadsEhPaginadaEOrdenada() {
        Session admin = registerActiveTenant();
        for (int i = 1; i <= 5; i++) {
            createLead(admin, "Lead " + i, null);
        }

        Response page = api.get("/api/leads?page=1&size=2&sort=name,asc", admin.accessToken());

        assertThat(page.body().path("totalElements").asLong()).isEqualTo(5);
        assertThat(page.body().path("totalPages").asInt()).isEqualTo(3);
        assertThat(page.body().path("content").get(0).path("name").asText()).isEqualTo("Lead 3");
    }

    @Test
    void resumoContaOsLeadsQueAPessoaVeEOsDosUltimos30Dias() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        UUID old = createLead(admin, "Antigo do administrador", null);
        createLead(admin, "Novo do administrador", null);
        UUID sellerOld = createLead(seller, "Antigo do vendedor", null);
        createLead(seller, "Novo do vendedor", null);
        createLead(registerActiveTenant(), "De outra empresa", null);
        setCreatedAt(old, Instant.now().minus(Duration.ofDays(31)));
        setCreatedAt(sellerOld, Instant.now().minus(Duration.ofDays(29)));

        Response all = api.get("/api/leads/summary", admin.accessToken());
        assertThat(all.body().path("total").asLong()).isEqualTo(4);
        assertThat(all.body().path("newLast30Days").asLong()).isEqualTo(3);

        Response own = api.get("/api/leads/summary", seller.accessToken());
        assertThat(own.body().path("total").asLong()).isEqualTo(2);
        assertThat(own.body().path("newLast30Days").asLong()).isEqualTo(2);
    }

    private void setCreatedAt(UUID leadId, Instant instant) {
        jdbc.sql("update leads set created_at = :instant where id = :id")
                .param("instant", Timestamp.from(instant)).param("id", leadId).update();
    }

    @Test
    void empresaNovaTemFunilPadrao() {
        Session admin = registerActiveTenant();

        Response stages = api.get("/api/pipeline/stages", admin.accessToken());

        assertThat(names(stages.body())).containsExactly(
                "Novo Lead", "Contato Feito", "Proposta/Diagnóstico", "Fechado Ganho", "Fechado Perdido");
        assertThat(stages.body().get(3).path("type").asText()).isEqualTo("WON");
        assertThat(stages.body().get(4).path("type").asText()).isEqualTo("LOST");
    }

    @Test
    void oportunidadeComecaNaPrimeiraEtapaEFechaAoMoverParaGanho() {
        Session admin = registerActiveTenant();
        UUID leadId = createLead(admin, "Cliente Funil", null);
        JsonNode stages = api.get("/api/pipeline/stages", admin.accessToken()).body();

        Response deal = api.post("/api/deals", Map.of("title", "Consultoria anual", "leadId", leadId, "value", 12000.50),
                admin.accessToken());
        assertThat(deal.status()).isEqualTo(201);
        assertThat(deal.text("stageId")).isEqualTo(stages.get(0).path("id").asText());
        assertThat(deal.body().path("closedAt").isNull()).isTrue();

        Response won = api.patch("/api/deals/" + deal.text("id") + "/stage",
                Map.of("stageId", stages.get(3).path("id").asText()), admin.accessToken());
        assertThat(won.status()).isEqualTo(200);
        assertThat(won.body().path("closedAt").isNull()).isFalse();
        assertThat(updatedAt(won)).as("mover conta como mudança já na resposta").isAfter(updatedAt(deal));

        Response reopened = api.patch("/api/deals/" + deal.text("id") + "/stage",
                Map.of("stageId", stages.get(1).path("id").asText()), admin.accessToken());
        assertThat(reopened.body().path("closedAt").isNull()).isTrue();

        Response edited = api.put("/api/deals/" + deal.text("id"), Map.of("title", "Consultoria semestral",
                "leadId", leadId, "value", 6000), admin.accessToken());
        assertThat(updatedAt(edited)).as("editar também").isAfter(updatedAt(reopened));

        Response board = api.get("/api/deals?leadId=" + leadId, admin.accessToken());
        assertThat(board.body().size()).isEqualTo(1);
        assertThat(board.body().get(0).path("lead").path("name").asText()).isEqualTo("Cliente Funil");
    }

    @Test
    void oportunidadeComValorNegativoEhRejeitada() {
        Session admin = registerActiveTenant();
        UUID leadId = createLead(admin, "Cliente", null);

        Response response = api.post("/api/deals", Map.of("title", "X", "leadId", leadId, "value", -1), admin.accessToken());

        assertThat(response.status()).isEqualTo(400);
        assertThat(response.body().path("errors").has("value")).isTrue();
    }

    @Test
    void filtrosDeFollowUpUsamOFusoDaEmpresa() {
        Session admin = registerActiveTenant();
        UUID leadId = createLead(admin, "Cliente Follow-up", null);
        Instant todayNoon = LocalDate.now(SAO_PAULO).atTime(LocalTime.NOON).atZone(SAO_PAULO).toInstant();
        Instant twoDaysAgo = Instant.now().minus(Duration.ofDays(2));
        Instant inTwoDays = Instant.now().plus(Duration.ofDays(2));

        String today = createFollowUp(admin, "Ligar hoje", todayNoon, leadId);
        String overdue = createFollowUp(admin, "Atrasado", twoDaysAgo, leadId);
        String upcoming = createFollowUp(admin, "Próxima semana", inTwoDays, null);

        assertThat(ids(api.get("/api/follow-ups?filter=TODAY", admin.accessToken()).body())).containsExactly(today);
        assertThat(ids(api.get("/api/follow-ups?filter=OVERDUE", admin.accessToken()).body())).contains(overdue)
                .doesNotContain(upcoming);
        assertThat(ids(api.get("/api/follow-ups?filter=UPCOMING", admin.accessToken()).body())).contains(upcoming)
                .doesNotContain(overdue);
        assertThat(ids(api.get("/api/follow-ups?filter=ALL&leadId=" + leadId, admin.accessToken()).body()))
                .containsExactlyInAnyOrder(today, overdue);

        Response overdueItem = api.get("/api/follow-ups?filter=OVERDUE", admin.accessToken());
        assertThat(overdueItem.body().get(0).path("overdue").asBoolean()).isTrue();
        assertThat(overdueItem.body().get(0).path("lead").path("id").asText()).isEqualTo(leadId.toString());

        Response completed = api.patch("/api/follow-ups/" + overdue + "/complete", null, admin.accessToken());
        assertThat(completed.text("status")).isEqualTo("DONE");
        assertThat(completed.body().path("overdue").asBoolean()).isFalse();
        assertThat(ids(api.get("/api/follow-ups?filter=DONE", admin.accessToken()).body())).containsExactly(overdue);
        assertThat(ids(api.get("/api/follow-ups?filter=OVERDUE", admin.accessToken()).body())).doesNotContain(overdue);

        Response reopened = api.patch("/api/follow-ups/" + overdue + "/reopen", null, admin.accessToken());
        assertThat(reopened.text("status")).isEqualTo("PENDING");
    }

    @Test
    void followUpVinculadoAOportunidadeHerdaOLead() {
        Session admin = registerActiveTenant();
        UUID leadId = createLead(admin, "Cliente", null);
        String dealId = api.post("/api/deals", Map.of("title", "Proposta", "leadId", leadId, "value", 100),
                admin.accessToken()).text("id");

        Response followUp = api.post("/api/follow-ups", Map.of("title", "Enviar proposta",
                "dueAt", Instant.now().plus(Duration.ofHours(1)).toString(), "dealId", dealId), admin.accessToken());

        assertThat(followUp.status()).isEqualTo(201);
        assertThat(followUp.body().path("deal").path("id").asText()).isEqualTo(dealId);
        assertThat(followUp.body().path("lead").path("id").asText()).isEqualTo(leadId.toString());
    }

    @Test
    void dashboardConsolidaIndicadoresDaEmpresa() {
        Session admin = registerActiveTenant();
        UUID leadA = createLead(admin, "Lead A", null);
        createLead(admin, "Lead B", null);
        JsonNode stages = api.get("/api/pipeline/stages", admin.accessToken()).body();
        String won = api.post("/api/deals", Map.of("title", "Ganha", "leadId", leadA, "value", 12000.50),
                admin.accessToken()).text("id");
        api.patch("/api/deals/" + won + "/stage", Map.of("stageId", stages.get(3).path("id").asText()), admin.accessToken());
        String lost = api.post("/api/deals", Map.of("title", "Perdida", "leadId", leadA, "value", 500),
                admin.accessToken()).text("id");
        api.patch("/api/deals/" + lost + "/stage", Map.of("stageId", stages.get(4).path("id").asText()), admin.accessToken());
        api.post("/api/deals", Map.of("title", "Aberta", "leadId", leadA, "value", 3000,
                "stageId", stages.get(2).path("id").asText()), admin.accessToken());
        createFollowUp(admin, "Atrasado", Instant.now().minus(Duration.ofDays(1)), leadA);

        Response dashboard = api.get("/api/dashboard", admin.accessToken());

        JsonNode body = dashboard.body();
        assertThat(dashboard.status()).isEqualTo(200);
        assertThat(body.path("totalLeads").asLong()).isEqualTo(2);
        assertThat(body.path("newLeadsLast30Days").asLong()).isEqualTo(2);
        assertThat(body.path("openDeals").asLong()).isEqualTo(1);
        assertThat(body.path("pipelineValue").decimalValue()).isEqualByComparingTo("3000");
        assertThat(body.path("wonDeals").asLong()).isEqualTo(1);
        assertThat(body.path("wonValue").decimalValue()).isEqualByComparingTo("12000.50");
        assertThat(body.path("lostDeals").asLong()).isEqualTo(1);
        assertThat(body.path("conversionRate").asDouble()).isEqualTo(0.5);
        assertThat(body.path("followUpsOverdue").asLong()).isEqualTo(1);
        assertThat(body.path("dealsByStage").size()).isEqualTo(5);
        assertThat(body.path("team").size()).isEqualTo(1);
        assertThat(body.path("team").get(0).path("wonValue").decimalValue()).isEqualByComparingTo("12000.50");
    }

    private String createFollowUp(Session session, String title, Instant dueAt, UUID leadId) {
        Map<String, Object> body = leadId == null
                ? Map.of("title", title, "dueAt", dueAt.toString())
                : Map.of("title", title, "dueAt", dueAt.toString(), "leadId", leadId);
        Response response = api.post("/api/follow-ups", body, session.accessToken());
        assertThat(response.status()).as(response.toString()).isEqualTo(201);
        return response.text("id");
    }

    private static Instant updatedAt(Response deal) {
        return Instant.parse(deal.text("updatedAt"));
    }

    private static List<String> ids(JsonNode array) {
        List<String> ids = new ArrayList<>();
        array.forEach(node -> ids.add(node.path("id").asText()));
        return ids;
    }

    private static List<String> names(JsonNode array) {
        List<String> names = new ArrayList<>();
        array.forEach(node -> names.add(node.path("name").asText()));
        return names;
    }
}
