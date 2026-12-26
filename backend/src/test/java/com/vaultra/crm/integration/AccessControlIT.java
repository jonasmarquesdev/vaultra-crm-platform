package com.vaultra.crm.integration;

import com.vaultra.crm.integration.support.Api.Response;
import com.vaultra.crm.integration.support.IntegrationTest;
import com.vaultra.crm.integration.support.Session;
import com.vaultra.crm.user.Role;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Isolamento entre empresas (multi-tenancy) e permissões por perfil (RBAC).
 */
class AccessControlIT extends IntegrationTest {

    @Test
    void empresaNaoEnxergaNemAlteraDadosDeOutraEmpresa() {
        Session tenantA = registerActiveTenant();
        Session tenantB = registerActiveTenant();
        UUID leadA = createLead(tenantA, "Lead da empresa A", "11999990000");
        String dealA = api.post("/api/deals", Map.of("title", "Deal A", "leadId", leadA, "value", 100),
                tenantA.accessToken()).text("id");

        assertThat(api.get("/api/leads/" + leadA, tenantB.accessToken()).status()).isEqualTo(404);
        assertThat(api.put("/api/leads/" + leadA, Map.of("name", "Invadido", "source", "OTHER"),
                tenantB.accessToken()).status()).isEqualTo(404);
        assertThat(api.delete("/api/leads/" + leadA, tenantB.accessToken()).status()).isEqualTo(404);
        assertThat(api.get("/api/leads?search=empresa", tenantB.accessToken()).body().path("totalElements").asLong())
                .isZero();

        assertThat(api.get("/api/deals/" + dealA, tenantB.accessToken()).status()).isEqualTo(404);
        assertThat(api.get("/api/deals", tenantB.accessToken()).body().size()).isZero();
        assertThat(api.post("/api/deals", Map.of("title", "Usando lead alheio", "leadId", leadA, "value", 1),
                tenantB.accessToken()).status()).isEqualTo(404);
        assertThat(api.post("/api/follow-ups", Map.of("title", "x", "dueAt", Instant.now().toString(), "leadId", leadA),
                tenantB.accessToken()).status()).isEqualTo(404);

        String stageOfA = api.get("/api/pipeline/stages", tenantA.accessToken()).body().get(1).path("id").asText();
        String leadB = createLead(tenantB, "Lead B", null).toString();
        assertThat(api.post("/api/deals", Map.of("title", "Etapa alheia", "leadId", leadB, "value", 1,
                "stageId", stageOfA), tenantB.accessToken()).status()).isEqualTo(404);

        assertThat(api.get("/api/dashboard", tenantB.accessToken()).body().path("totalLeads").asLong()).isEqualTo(1);
        assertThat(api.get("/api/leads/" + leadA, tenantA.accessToken()).text("name")).isEqualTo("Lead da empresa A");
    }

    @Test
    void adminNaoGerenciaUsuarioDeOutraEmpresa() {
        Session tenantA = registerActiveTenant();
        Session tenantB = registerActiveTenant();
        Session sellerA = createMember(tenantA, Role.VENDEDOR);

        Response response = api.patch("/api/team/" + sellerA.userId(), Map.of("active", false), tenantB.accessToken());

        assertThat(response.status()).isEqualTo(404);
        assertThat(api.post("/api/auth/login", Map.of("email", sellerA.email(), "password", PASSWORD), null).status())
                .isEqualTo(200);
    }

    @Test
    void vendedorVeApenasOsPropriosDados() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        UUID adminLead = createLead(admin, "Lead do admin", null);
        UUID sellerLead = createLead(seller, "Lead do vendedor", null);
        api.post("/api/deals", Map.of("title", "Deal do admin", "leadId", adminLead, "value", 100), admin.accessToken());

        Response leads = api.get("/api/leads", seller.accessToken());
        assertThat(leads.body().path("totalElements").asLong()).isEqualTo(1);
        assertThat(leads.body().path("content").get(0).path("id").asText()).isEqualTo(sellerLead.toString());
        assertThat(api.get("/api/leads/" + adminLead, seller.accessToken()).status()).isEqualTo(404);
        assertThat(api.get("/api/deals", seller.accessToken()).body().size()).isZero();
        assertThat(api.get("/api/dashboard", seller.accessToken()).body().path("team").size()).isZero();

        // O admin enxerga tudo, inclusive o lead do vendedor.
        assertThat(api.get("/api/leads", admin.accessToken()).body().path("totalElements").asLong()).isEqualTo(2);
    }

    @Test
    void vendedorNaoAtribuiRegistrosAOutrosUsuarios() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);

        Response lead = api.post("/api/leads", Map.of("name", "Lead", "source", "OTHER", "ownerId", admin.userId()),
                seller.accessToken());

        assertThat(lead.status()).isEqualTo(403);
        assertThat(lead.text("code")).isEqualTo("FORBIDDEN_ASSIGNMENT");
    }

    @Test
    void adminAtribuiLeadParaVendedor() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);

        Response lead = api.post("/api/leads", Map.of("name", "Lead atribuído", "source", "OTHER",
                "ownerId", seller.userId()), admin.accessToken());

        assertThat(lead.status()).isEqualTo(201);
        assertThat(api.get("/api/leads/" + lead.text("id"), seller.accessToken()).status()).isEqualTo(200);
    }

    @Test
    void endpointsAdministrativosExigemPerfilAdmin() {
        Session admin = registerActiveTenant();
        Session attendant = createMember(admin, Role.ATENDENTE);

        assertThat(api.get("/api/team", attendant.accessToken()).status()).isEqualTo(403);
        assertThat(api.post("/api/team", Map.of("name", "X", "email", uniqueEmail("x"), "password", PASSWORD,
                "role", "VENDEDOR"), attendant.accessToken()).status()).isEqualTo(403);
        assertThat(api.get("/api/settings/whatsapp", attendant.accessToken()).status()).isEqualTo(403);
        assertThat(api.post("/api/billing/checkout", null, attendant.accessToken()).status()).isEqualTo(403);
        assertThat(api.post("/api/billing/portal", null, attendant.accessToken()).status()).isEqualTo(403);

        Response options = api.get("/api/team/options", attendant.accessToken());
        assertThat(options.status()).isEqualTo(200);
        assertThat(options.body().size()).isEqualTo(2);
    }

    @Test
    void adminNaoPodeAlterarOProprioPerfilNemSeDesativar() {
        Session admin = registerActiveTenant();

        Response role = api.patch("/api/team/" + admin.userId(), Map.of("role", "VENDEDOR"), admin.accessToken());
        Response active = api.patch("/api/team/" + admin.userId(), Map.of("active", false), admin.accessToken());

        assertThat(role.text("code")).isEqualTo("CANNOT_CHANGE_OWN_ROLE");
        assertThat(active.text("code")).isEqualTo("CANNOT_DEACTIVATE_SELF");
    }

    @Test
    void registroDeQuemSaiuDaEquipePodeSerEditadoSemTrocarOResponsavel() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        UUID leadId = createLead(seller, "Lead de quem saiu", null);
        String dealId = api.post("/api/deals", Map.of("title", "Negócio", "leadId", leadId, "value", 100),
                seller.accessToken()).text("id");
        String dueAt = Instant.now().plus(Duration.ofDays(1)).toString();
        String taskId = api.post("/api/follow-ups", Map.of("title", "Ligar", "dueAt", dueAt), seller.accessToken())
                .text("id");
        UUID otherLead = createLead(admin, "Lead do administrador", null);
        api.patch("/api/team/" + seller.userId(), Map.of("active", false), admin.accessToken());

        // As telas reenviam o responsável atual junto com o que mudou.
        Map<String, Object> lead = Map.of("name", "Lead editado", "source", "OTHER", "ownerId", seller.userId());
        Response editedLead = api.put("/api/leads/" + leadId, lead, admin.accessToken());
        assertThat(editedLead.status()).as(editedLead.toString()).isEqualTo(200);
        assertThat(editedLead.text("name")).isEqualTo("Lead editado");
        assertThat(editedLead.body().path("owner").path("id").asText()).isEqualTo(seller.userId().toString());

        Response editedDeal = api.put("/api/deals/" + dealId, Map.of("title", "Negócio editado", "leadId", leadId,
                "value", 200, "ownerId", seller.userId()), admin.accessToken());
        assertThat(editedDeal.status()).as(editedDeal.toString()).isEqualTo(200);

        Response editedTask = api.put("/api/follow-ups/" + taskId, Map.of("title", "Ligar de novo", "dueAt", dueAt,
                "assigneeId", seller.userId()), admin.accessToken());
        assertThat(editedTask.status()).as(editedTask.toString()).isEqualTo(200);

        // O filtro acha o que ficou com a pessoa, para repassar.
        assertThat(api.get("/api/leads?ownerId=" + seller.userId(), admin.accessToken()).body()
                .path("totalElements").asLong()).isEqualTo(1);
        assertThat(api.get("/api/deals?ownerId=" + seller.userId(), admin.accessToken()).body().size()).isEqualTo(1);
        assertThat(api.get("/api/follow-ups?filter=ALL&assigneeId=" + seller.userId(), admin.accessToken()).body()
                .size()).isEqualTo(1);

        // Continua sem poder receber registros novos nem os de outra pessoa.
        assertThat(api.put("/api/leads/" + otherLead, lead, admin.accessToken()).status()).isEqualTo(404);
        assertThat(api.post("/api/leads", lead, admin.accessToken()).status()).isEqualTo(404);
    }
}
