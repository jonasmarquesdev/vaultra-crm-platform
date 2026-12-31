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
import java.time.ZoneId;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Período do dashboard e desempenho da equipe.
 */
class DashboardIT extends IntegrationTest {

    private static final ZoneId SAO_PAULO = ZoneId.of("America/Sao_Paulo");
    private static final int OPEN = 0;
    private static final int WON = 3;
    private static final int LOST = 4;

    @Test
    void periodoFiltraLeadsNovosEFechamentosMasNaoOQueEstaEmAberto() {
        Session admin = registerActiveTenant();
        UUID antigo = createLead(admin, "Lead de 60 dias", null);
        UUID novo = createLead(admin, "Lead de hoje", null);
        setCreatedAt(antigo, daysAgo(60));
        createDeal(admin, antigo, WON, 1000, 60);
        createDeal(admin, antigo, WON, 200, 10);
        createDeal(admin, antigo, LOST, 50, 60);
        createDeal(admin, novo, LOST, 60, 3);
        createDeal(admin, novo, LOST, 70, 20);
        createDeal(admin, antigo, OPEN, 4000, null);
        createFollowUp(admin, antigo, daysAgo(50));

        JsonNode last30 = dashboard(admin, "?days=30");
        assertThat(last30.path("days").asInt()).isEqualTo(30);
        assertThat(last30.path("totalLeads").asLong()).isEqualTo(2);
        assertThat(last30.path("newLeads").asLong()).isEqualTo(1);
        assertDeals(last30, 1, "200", 2);
        assertThat(last30.path("conversionRate").asDouble()).isEqualTo(1 / 3.0);
        assertThat(last30.path("dealsByStage").get(WON).path("value").decimalValue()).isEqualByComparingTo("200");
        assertThat(last30.path("dealsByStage").get(LOST).path("count").asLong()).isEqualTo(2);

        assertDeals(dashboard(admin, "?days=7"), 0, "0", 1);
        assertDeals(dashboard(admin, "?days=90"), 2, "1200", 3);
        JsonNode all = dashboard(admin, "");
        assertDeals(all, 2, "1200", 3);
        assertThat(all.path("days").isNull()).isTrue();
        assertThat(all.path("newLeads").asLong()).isEqualTo(2);

        // O que está em aberto e as tarefas são a situação de agora, em qualquer período.
        for (JsonNode body : new JsonNode[]{dashboard(admin, "?days=7"), last30, all}) {
            assertThat(body.path("openDeals").asLong()).isEqualTo(1);
            assertThat(body.path("pipelineValue").decimalValue()).isEqualByComparingTo("4000");
            assertThat(body.path("dealsByStage").get(OPEN).path("count").asLong()).isEqualTo(1);
            assertThat(body.path("followUpsOverdue").asLong()).isEqualTo(1);
        }
    }

    @Test
    void periodoComecaAMeiaNoiteNoFusoDaEmpresa() {
        Session admin = registerActiveTenant();
        Instant inicio = LocalDate.now(SAO_PAULO).minusDays(29).atStartOfDay(SAO_PAULO).toInstant();
        setCreatedAt(createLead(admin, "No primeiro minuto", null), inicio);
        setCreatedAt(createLead(admin, "Um segundo antes", null), inicio.minusSeconds(1));

        assertThat(dashboard(admin, "?days=30").path("newLeads").asLong()).isEqualTo(1);
        assertThat(dashboard(admin, "?days=31").path("newLeads").asLong()).isEqualTo(2);
        assertThat(api.get("/api/leads/summary", admin.accessToken()).body().path("newLast30Days").asLong()).isEqualTo(1);
    }

    @Test
    void periodoForaDoLimiteEhRecusado() {
        Session admin = registerActiveTenant();

        for (String days : new String[]{"0", "-7", "3651"}) {
            Response response = api.get("/api/dashboard?days=" + days, admin.accessToken());
            assertThat(response.status()).isEqualTo(400);
            assertThat(response.text("code")).isEqualTo("INVALID_PERIOD");
        }
    }

    @Test
    void interessesContamLeadsNovosEVendasDoPeriodo() {
        Session admin = registerActiveTenant();
        JsonNode interest = api.get("/api/catalog", admin.accessToken()).body().get(0);
        UUID antigo = createLeadWithInterest(admin, "Antigo", interest.path("id").asText());
        createLeadWithInterest(admin, "Novo", interest.path("id").asText());
        setCreatedAt(antigo, daysAgo(60));
        createDeal(admin, antigo, WON, 500, 5);
        createDeal(admin, antigo, WON, 900, 60);

        JsonNode last30 = dashboard(admin, "?days=30").path("byInterest").get(0);
        assertThat(last30.path("leads").asLong()).isEqualTo(1);
        assertThat(last30.path("wonDeals").asLong()).isEqualTo(1);
        assertThat(last30.path("wonValue").decimalValue()).isEqualByComparingTo("500");

        JsonNode all = dashboard(admin, "").path("byInterest").get(0);
        assertThat(all.path("leads").asLong()).isEqualTo(2);
        assertThat(all.path("wonDeals").asLong()).isEqualTo(2);
    }

    @Test
    void equipeVemDoMaiorValorGanhoParaOMenorESomaOsTotaisDaEmpresa() {
        Session admin = registerActiveTenant();
        Session first = createMember(admin, Role.VENDEDOR);
        Session second = createMember(admin, Role.ATENDENTE);
        Session gone = createMember(admin, Role.VENDEDOR);
        api.patch("/api/team/" + first.userId(), Map.of("jobTitle", "Consultora sênior"), admin.accessToken());
        createDeal(first, createLead(first, "Do primeiro", null), WON, 900, 2);
        UUID doSegundo = createLead(second, "Do segundo", null);
        createDeal(second, doSegundo, WON, 300, 2);
        createDeal(second, doSegundo, WON, 5000, 60);
        createDeal(second, doSegundo, OPEN, 10, null);
        UUID deQuemSaiu = createLead(gone, "De quem saiu", null);
        createDeal(gone, deQuemSaiu, WON, 7000, 2);
        createFollowUp(gone, deQuemSaiu, daysAgo(1));
        api.patch("/api/team/" + gone.userId(), Map.of("active", false), admin.accessToken());
        UUID semResponsavel = createLead(admin, "Sem responsável", null);
        jdbc.sql("update leads set owner_id = null where id = :id").param("id", semResponsavel).update();

        JsonNode body = dashboard(admin, "?days=30");
        JsonNode team = body.path("team");

        assertThat(team.size()).isEqualTo(4);
        assertThat(team.get(0).path("userId").asText()).isEqualTo(first.userId().toString());
        assertThat(team.get(0).path("jobTitle").asText()).isEqualTo("Consultora sênior");
        assertThat(team.get(0).path("wonValue").decimalValue()).isEqualByComparingTo("900");
        assertThat(team.get(1).path("userId").asText()).isEqualTo(second.userId().toString());
        assertThat(team.get(1).path("jobTitle").isNull()).isTrue();
        assertThat(team.get(1).path("wonDeals").asLong()).isEqualTo(1);
        assertThat(team.get(1).path("openDeals").asLong()).isEqualTo(1);
        assertThat(team.get(2).path("userId").asText()).isEqualTo(admin.userId().toString());
        // A linha sem pessoa fica por último, mesmo com o maior valor.
        JsonNode others = team.get(3);
        assertThat(others.path("userId").isNull()).isTrue();
        assertThat(others.path("name").isNull()).isTrue();
        assertThat(others.path("role").isNull()).isTrue();
        assertThat(others.path("leads").asLong()).isEqualTo(2);
        assertThat(others.path("pendingFollowUps").asLong()).isEqualTo(1);
        assertThat(others.path("overdueFollowUps").asLong()).isEqualTo(1);
        assertTeamSumsTo(body);

        assertTeamSumsTo(dashboard(admin, ""));
        assertThat(dashboard(admin, "").path("team").get(0).path("userId").asText())
                .isEqualTo(second.userId().toString());
        assertThat(dashboard(first, "?days=30").path("team").size()).isZero();
    }

    @Test
    void equipeSemNadaForaDelaNaoTemALinhaSemPessoa() {
        Session admin = registerActiveTenant();
        createDeal(admin, createLead(admin, "Lead", null), WON, 100, 1);

        JsonNode team = dashboard(admin, "?days=30").path("team");

        assertThat(team.size()).isEqualTo(1);
        assertThat(team.get(0).path("userId").asText()).isEqualTo(admin.userId().toString());
    }

    // ---------------------------------------------------------------- apoio

    private JsonNode dashboard(Session session, String query) {
        Response response = api.get("/api/dashboard" + query, session.accessToken());
        assertThat(response.status()).as(response.toString()).isEqualTo(200);
        return response.body();
    }

    private static void assertDeals(JsonNode body, long won, String wonValue, long lost) {
        assertThat(body.path("wonDeals").asLong()).isEqualTo(won);
        assertThat(body.path("wonValue").decimalValue()).isEqualByComparingTo(wonValue);
        assertThat(body.path("lostDeals").asLong()).isEqualTo(lost);
    }

    private static void assertTeamSumsTo(JsonNode body) {
        long leads = 0;
        long openDeals = 0;
        long wonDeals = 0;
        double wonValue = 0;
        for (JsonNode member : body.path("team")) {
            leads += member.path("leads").asLong();
            openDeals += member.path("openDeals").asLong();
            wonDeals += member.path("wonDeals").asLong();
            wonValue += member.path("wonValue").asDouble();
        }
        assertThat(leads).isEqualTo(body.path("newLeads").asLong());
        assertThat(openDeals).isEqualTo(body.path("openDeals").asLong());
        assertThat(wonDeals).isEqualTo(body.path("wonDeals").asLong());
        assertThat(wonValue).isEqualTo(body.path("wonValue").asDouble());
    }

    /** @param closedDaysAgo quando a oportunidade fechou; nulo para as que estão em aberto. */
    private void createDeal(Session session, UUID leadId, int stage, int value, Integer closedDaysAgo) {
        String stageId = api.get("/api/pipeline/stages", session.accessToken()).body().get(stage).path("id").asText();
        Response deal = api.post("/api/deals", Map.of("title", "Contrato", "leadId", leadId, "value", value,
                "stageId", stageId), session.accessToken());
        assertThat(deal.status()).as(deal.toString()).isEqualTo(201);
        if (closedDaysAgo != null) {
            jdbc.sql("update deals set closed_at = :at where id = :id")
                    .param("at", Timestamp.from(daysAgo(closedDaysAgo)))
                    .param("id", UUID.fromString(deal.text("id"))).update();
        }
    }

    private UUID createLeadWithInterest(Session session, String name, String interestId) {
        return UUID.fromString(api.post("/api/leads", Map.of("name", name, "source", "OTHER", "interestId", interestId),
                session.accessToken()).text("id"));
    }

    private void createFollowUp(Session session, UUID leadId, Instant dueAt) {
        Response response = api.post("/api/follow-ups", Map.of("title", "Retornar", "dueAt", dueAt.toString(),
                "leadId", leadId), session.accessToken());
        assertThat(response.status()).as(response.toString()).isEqualTo(201);
    }

    private void setCreatedAt(UUID leadId, Instant instant) {
        jdbc.sql("update leads set created_at = :at where id = :id")
                .param("at", Timestamp.from(instant)).param("id", leadId).update();
    }

    private static Instant daysAgo(int days) {
        return Instant.now().minus(Duration.ofDays(days));
    }
}
