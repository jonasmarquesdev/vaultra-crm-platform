package com.vaultra.crm.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.vaultra.crm.integration.support.Api.Response;
import com.vaultra.crm.integration.support.IntegrationTest;
import com.vaultra.crm.integration.support.Session;
import com.vaultra.crm.user.Role;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Dados da empresa em Configurações › Empresa (cidade e UF).
 */
class CompanySettingsIT extends IntegrationTest {

    @Test
    void cidadeSalvaPeloAdministradorApareceParaAEquipe() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        Session otherTenant = registerActiveTenant();
        assertThat(tenantOf(seller).path("city").isNull()).isTrue();

        Response saved = save(admin, "  São Paulo ", "SP");

        assertThat(saved.status()).isEqualTo(200);
        assertThat(saved.text("city")).isEqualTo("São Paulo");
        assertThat(tenantOf(seller).path("city").asText()).isEqualTo("São Paulo");
        assertThat(tenantOf(seller).path("state").asText()).isEqualTo("SP");
        assertThat(tenantOf(otherTenant).path("city").isNull()).isTrue();
    }

    @Test
    void cidadeEUfSaoSalvasEApagadasJuntas() {
        Session admin = registerActiveTenant();
        save(admin, "Campinas", "SP");

        assertThat(save(admin, "Campinas", null).text("code")).isEqualTo("INCOMPLETE_LOCATION");
        assertThat(save(admin, " ", "SP").text("code")).isEqualTo("INCOMPLETE_LOCATION");
        assertThat(tenantOf(admin).path("city").asText()).isEqualTo("Campinas");

        assertThat(save(admin, "", null).status()).isEqualTo(200);
        assertThat(tenantOf(admin).path("city").isNull()).isTrue();
        assertThat(tenantOf(admin).path("state").isNull()).isTrue();
    }

    @Test
    void dadosInvalidosSaoRecusados() {
        Session admin = registerActiveTenant();

        assertThat(save(admin, "Lisboa", "XX").status()).isEqualTo(400);
        assertThat(save(admin, "x".repeat(81), "SP").status()).isEqualTo(400);
    }

    @Test
    void soOAdministradorAlteraOsDadosDaEmpresa() {
        Session admin = registerActiveTenant();

        assertThat(save(createMember(admin, Role.VENDEDOR), "Campinas", "SP").status()).isEqualTo(403);
        assertThat(tenantOf(admin).path("city").isNull()).isTrue();
    }

    private Response save(Session session, String city, String state) {
        Map<String, Object> body = new HashMap<>();
        body.put("city", city);
        body.put("state", state);
        return api.put("/api/settings/company", body, session.accessToken());
    }

    private JsonNode tenantOf(Session session) {
        return api.get("/api/auth/me", session.accessToken()).body().path("tenant");
    }
}
