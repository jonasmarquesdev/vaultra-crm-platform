package com.vaultra.crm.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.vaultra.crm.integration.support.Api.Response;
import com.vaultra.crm.integration.support.IntegrationTest;
import com.vaultra.crm.integration.support.Session;
import com.vaultra.crm.user.Role;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Catálogo de interesses/serviços: presets do cadastro, edição pelo administrador, uso nos leads, no funil
 * e no dashboard, e os campos opcionais de qualificação do lead.
 */
class CatalogIT extends IntegrationTest {

    @Test
    void presetsSaoPublicosParaATelaDeCadastro() {
        Response presets = api.get("/api/auth/catalog-presets", null);

        assertThat(presets.status()).isEqualTo(200);
        assertThat(texts(presets.body(), "id")).containsExactly("PLANEJAMENTO", "INVESTIMENTOS", "BPO", "MISTO");
        assertThat(presets.body().get(3).path("isDefault").asBoolean()).isTrue();
    }

    @Test
    void cadastroSemEscolhaUsaOCatalogoPadrao() {
        Session admin = activate(registerTenant());

        assertThat(texts(catalog(admin), "name")).containsExactly("Planejamento financeiro", "Investimentos",
                "Previdência privada", "Seguros", "Consórcio", "BPO financeiro");
    }

    @Test
    void cadastroComPresetOuItensEditados() {
        Session investimentos = activate(registerTenant(Map.of("catalogPreset", "INVESTIMENTOS")));
        assertThat(texts(catalog(investimentos), "name")).first().isEqualTo("Consultoria de investimentos");

        // Itens editados na tela de cadastro vencem o preset; vazios e repetidos são descartados.
        Session editado = activate(registerTenant(Map.of("catalogPreset", "BPO",
                "catalogItems", List.of("BPO financeiro", " ", "Valuation", "bpo financeiro"))));
        assertThat(texts(catalog(editado), "name")).containsExactly("BPO financeiro", "Valuation");
    }

    @Test
    void administradorCriaEditaDesativaEReordena() {
        Session admin = activate(registerTenant(Map.of("catalogItems", List.of("A", "B"))));

        Response created = api.post("/api/catalog", Map.of("name", "Seguro de vida"), admin.accessToken());
        assertThat(created.status()).isEqualTo(201);
        assertThat(created.body().path("position").asInt()).isEqualTo(2);
        assertThat(created.body().path("active").asBoolean()).isTrue();

        Response duplicated = api.post("/api/catalog", Map.of("name", "seguro DE VIDA"), admin.accessToken());
        assertThat(duplicated.status()).isEqualTo(409);
        assertThat(duplicated.text("code")).isEqualTo("CATALOG_ITEM_NAME_IN_USE");

        String id = created.text("id");
        Response renamed = api.put("/api/catalog/" + id, Map.of("name", "Seguros", "active", false), admin.accessToken());
        assertThat(renamed.text("name")).isEqualTo("Seguros");
        assertThat(renamed.body().path("active").asBoolean()).isFalse();

        List<String> ids = texts(catalog(admin), "id");
        List<String> reversed = new ArrayList<>(ids.reversed());
        Response reordered = api.put("/api/catalog/order", Map.of("ids", reversed), admin.accessToken());
        assertThat(reordered.status()).isEqualTo(200);
        assertThat(texts(catalog(admin), "name")).containsExactly("Seguros", "B", "A");

        Response incomplete = api.put("/api/catalog/order", Map.of("ids", reversed.subList(0, 2)), admin.accessToken());
        assertThat(incomplete.status()).isEqualTo(422);
        assertThat(incomplete.text("code")).isEqualTo("INVALID_CATALOG_ORDER");
    }

    @Test
    void somenteOAdministradorAlteraOCatalogo() {
        Session admin = activate(registerTenant());
        Session vendedor = createMember(admin, Role.VENDEDOR);
        String itemId = catalog(admin).get(0).path("id").asText();

        assertThat(api.get("/api/catalog", vendedor.accessToken()).status()).isEqualTo(200);
        assertThat(api.post("/api/catalog", Map.of("name", "X"), vendedor.accessToken()).status()).isEqualTo(403);
        assertThat(api.put("/api/catalog/" + itemId, Map.of("name", "X"), vendedor.accessToken()).status())
                .isEqualTo(403);
    }

    @Test
    void empresaNaoUsaNemAlteraOCatalogoDeOutra() {
        Session empresaA = activate(registerTenant());
        Session empresaB = activate(registerTenant());
        String itemDeA = catalog(empresaA).get(0).path("id").asText();

        assertThat(api.put("/api/catalog/" + itemDeA, Map.of("name", "Invasão"), empresaB.accessToken()).status())
                .isEqualTo(404);
        Response lead = api.post("/api/leads", Map.of("name", "Lead B", "source", "REFERRAL", "interestId", itemDeA),
                empresaB.accessToken());
        assertThat(lead.status()).isEqualTo(404);
    }

    @Test
    void buscaDeLeadsPorInteresseSoQuandoPedida() {
        Session admin = activate(registerTenant());
        String previdencia = catalog(admin).get(2).path("id").asText();
        api.post("/api/leads", Map.of("name", "Ana", "source", "REFERRAL", "interestId", previdencia),
                admin.accessToken());
        createLead(admin, "Previna Seguros", null);
        createLead(admin, "Bruno", null);

        // O lead sem interesse continua sendo achado pelo nome.
        Response both = api.get("/api/leads?search=previ&searchInterest=true&sort=name,asc", admin.accessToken());
        assertThat(texts(both.body().path("content"), "name")).containsExactly("Ana", "Previna Seguros");
        assertThat(both.body().path("totalElements").asLong()).isEqualTo(2);

        Response nameOnly = api.get("/api/leads?search=previ", admin.accessToken());
        assertThat(texts(nameOnly.body().path("content"), "name")).containsExactly("Previna Seguros");
    }

    @Test
    void leadGuardaInteresseECamposOpcionaisEFiltraPorInteresse() {
        Session admin = activate(registerTenant());
        JsonNode catalog = catalog(admin);
        String previdencia = catalog.get(2).path("id").asText();
        String seguros = catalog.get(3).path("id").asText();

        Map<String, Object> body = new HashMap<>(Map.of("name", "Ana PJ", "source", "REFERRAL",
                "interestId", previdencia, "clientType", "PJ", "estimatedValue", 250000.75,
                "timeframe", "UP_TO_3_MONTHS", "notes", "Prefere contato à tarde"));
        Response created = api.post("/api/leads", body, admin.accessToken());
        assertThat(created.status()).as(created.toString()).isEqualTo(201);
        assertThat(created.body().path("interest").path("name").asText()).isEqualTo("Previdência privada");
        assertThat(created.text("clientType")).isEqualTo("PJ");
        assertThat(created.body().path("estimatedValue").decimalValue()).isEqualByComparingTo("250000.75");
        assertThat(created.text("timeframe")).isEqualTo("UP_TO_3_MONTHS");
        createLead(admin, "Sem interesse", null);

        Response filtered = api.get("/api/leads?interestId=" + previdencia, admin.accessToken());
        assertThat(texts(filtered.body().path("content"), "name")).containsExactly("Ana PJ");

        Response negative = api.post("/api/leads", Map.of("name", "X", "source", "OTHER", "estimatedValue", -10),
                admin.accessToken());
        assertThat(negative.status()).isEqualTo(400);
        assertThat(negative.body().path("errors").has("estimatedValue")).isTrue();

        // Interesse desativado continua no lead que já o tinha, mas não pode ser escolhido para outro.
        api.put("/api/catalog/" + previdencia, Map.of("name", "Previdência privada", "active", false), admin.accessToken());
        body.put("name", "Ana PJ Ltda");
        Response kept = api.put("/api/leads/" + created.text("id"), body, admin.accessToken());
        assertThat(kept.status()).isEqualTo(200);
        assertThat(kept.body().path("interest").path("active").asBoolean()).isFalse();
        Response rejected = api.post("/api/leads", Map.of("name", "Novo", "source", "OTHER", "interestId", previdencia),
                admin.accessToken());
        assertThat(rejected.status()).isEqualTo(422);
        assertThat(rejected.text("code")).isEqualTo("CATALOG_ITEM_INACTIVE");

        Response changed = api.put("/api/leads/" + created.text("id"), Map.of("name", "Ana PJ Ltda", "source", "REFERRAL",
                "interestId", seguros), admin.accessToken());
        assertThat(changed.body().path("interest").path("name").asText()).isEqualTo("Seguros");
        assertThat(changed.body().path("clientType").isNull()).isTrue();
    }

    @Test
    void funilEDashboardMostramOInteresse() {
        Session admin = activate(registerTenant());
        JsonNode catalog = catalog(admin);
        String planejamento = catalog.get(0).path("id").asText();
        String consorcio = catalog.get(4).path("id").asText();
        String leadPlanejamento = api.post("/api/leads", Map.of("name", "Lead P", "source", "REFERRAL",
                "interestId", planejamento), admin.accessToken()).text("id");
        String leadConsorcio = api.post("/api/leads", Map.of("name", "Lead C", "source", "REFERRAL",
                "interestId", consorcio), admin.accessToken()).text("id");
        createLead(admin, "Lead sem interesse", null);
        JsonNode stages = api.get("/api/pipeline/stages", admin.accessToken()).body();
        String won = stages.get(3).path("id").asText();

        Response deal = api.post("/api/deals", Map.of("title", "Plano", "leadId", leadPlanejamento, "value", 5000,
                "stageId", won), admin.accessToken());
        assertThat(deal.body().path("interest").path("name").asText()).isEqualTo("Planejamento financeiro");
        api.post("/api/deals", Map.of("title", "Carta", "leadId", leadConsorcio, "value", 800), admin.accessToken());

        JsonNode all = api.get("/api/dashboard", admin.accessToken()).body();
        assertThat(all.path("totalLeads").asLong()).isEqualTo(3);
        JsonNode byInterest = all.path("byInterest");
        JsonNode planejamentoMetric = find(byInterest, "interestId", planejamento);
        assertThat(planejamentoMetric.path("leads").asLong()).isEqualTo(1);
        assertThat(planejamentoMetric.path("wonDeals").asLong()).isEqualTo(1);
        assertThat(planejamentoMetric.path("wonValue").decimalValue()).isEqualByComparingTo("5000");
        // Itens ativos aparecem mesmo zerados; "Sem interesse" (id nulo) aparece porque tem lead.
        assertThat(byInterest.size()).isEqualTo(7);
        assertThat(byInterest.get(6).path("interestId").isNull()).isTrue();
        assertThat(byInterest.get(6).path("leads").asLong()).isEqualTo(1);

        JsonNode filtered = api.get("/api/dashboard?interestId=" + consorcio, admin.accessToken()).body();
        assertThat(filtered.path("totalLeads").asLong()).isEqualTo(1);
        assertThat(filtered.path("openDeals").asLong()).isEqualTo(1);
        assertThat(filtered.path("wonDeals").asLong()).isZero();
    }

    private Session activate(Session admin) {
        setSubscription(admin.tenantId(), "ACTIVE", 10);
        return admin;
    }

    private JsonNode catalog(Session session) {
        Response response = api.get("/api/catalog", session.accessToken());
        assertThat(response.status()).as(response.toString()).isEqualTo(200);
        return response.body();
    }

    private static List<String> texts(JsonNode array, String field) {
        List<String> values = new ArrayList<>();
        array.forEach(node -> values.add(node.path(field).asText()));
        return values;
    }

    private static JsonNode find(JsonNode array, String field, String value) {
        for (JsonNode node : array) {
            if (value.equals(node.path(field).asText())) {
                return node;
            }
        }
        throw new AssertionError("Nenhum item com " + field + "=" + value + " em " + array);
    }
}
