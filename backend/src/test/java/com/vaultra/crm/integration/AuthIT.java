package com.vaultra.crm.integration;

import com.vaultra.crm.integration.support.Api.Response;
import com.vaultra.crm.integration.support.IntegrationTest;
import com.vaultra.crm.integration.support.Session;
import com.vaultra.crm.user.Role;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AuthIT extends IntegrationTest {

    @Test
    void cadastroCriaEmpresaComAdminEAssinaturaPendente() {
        Session admin = registerTenant();

        Response me = api.get("/api/auth/me", admin.accessToken());

        assertThat(me.status()).isEqualTo(200);
        assertThat(me.text("role")).isEqualTo("ADMIN_EMPRESA");
        assertThat(me.body().path("tenant").path("subscriptionStatus").asText()).isEqualTo("INCOMPLETE");
        assertThat(me.body().path("tenant").path("seatLimit").asInt()).isEqualTo(3);
    }

    @Test
    void cadastroComEmailExistenteRetorna409() {
        Session admin = registerTenant();

        Response response = api.post("/api/auth/register", Map.of(
                "companyName", "Outra", "name", "Outro", "email", admin.email().toUpperCase(), "password", PASSWORD), null);

        assertThat(response.status()).isEqualTo(409);
        assertThat(response.text("code")).isEqualTo("EMAIL_IN_USE");
    }

    @Test
    void cadastroInvalidoRetornaErrosPorCampoEmPortugues() {
        Response response = api.post("/api/auth/register", Map.of(
                "companyName", "", "name", "X", "email", "invalido", "password", "123"), null);

        assertThat(response.status()).isEqualTo(400);
        assertThat(response.text("code")).isEqualTo("VALIDATION_ERROR");
        assertThat(response.body().path("errors").fieldNames()).toIterable()
                .contains("companyName", "email", "password");
        assertThat(response.body().path("errors").path("email").asText()).doesNotContain("must");
    }

    @Test
    void loginComSenhaErradaRetorna401() {
        Session admin = registerTenant();

        Response response = api.post("/api/auth/login", Map.of("email", admin.email(), "password", "errada-123"), null);

        assertThat(response.status()).isEqualTo(401);
        assertThat(response.text("code")).isEqualTo("INVALID_CREDENTIALS");
    }

    @Test
    void requisicaoSemTokenRetorna401() {
        assertThat(api.get("/api/leads", null).status()).isEqualTo(401);
        assertThat(api.get("/api/auth/me", "token-invalido").status()).isEqualTo(401);
    }

    @Test
    void refreshRotacionaTokenERejeitaReuso() {
        Session admin = registerTenant();

        Response refreshed = api.post("/api/auth/refresh", Map.of("refreshToken", admin.refreshToken()), null);
        assertThat(refreshed.status()).isEqualTo(200);
        assertThat(refreshed.text("refreshToken")).isNotEqualTo(admin.refreshToken());
        assertThat(api.get("/api/auth/me", refreshed.text("accessToken")).status()).isEqualTo(200);

        Response reused = api.post("/api/auth/refresh", Map.of("refreshToken", admin.refreshToken()), null);
        assertThat(reused.status()).isEqualTo(401);
        assertThat(reused.text("code")).isEqualTo("INVALID_REFRESH_TOKEN");
    }

    @Test
    void logoutRevogaRefreshToken() {
        Session admin = registerTenant();

        assertThat(api.post("/api/auth/logout", Map.of("refreshToken", admin.refreshToken()), null).status())
                .isEqualTo(204);

        assertThat(api.post("/api/auth/refresh", Map.of("refreshToken", admin.refreshToken()), null).status())
                .isEqualTo(401);
    }

    @Test
    void usuarioDesativadoNaoConsegueLogar() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);

        Response deactivated = api.patch("/api/team/" + seller.userId(), Map.of("active", false), admin.accessToken());
        assertThat(deactivated.status()).isEqualTo(200);

        Response login = api.post("/api/auth/login", Map.of("email", seller.email(), "password", PASSWORD), null);
        assertThat(login.status()).isEqualTo(401);
        assertThat(api.post("/api/auth/refresh", Map.of("refreshToken", seller.refreshToken()), null).status())
                .isEqualTo(401);
    }
}
