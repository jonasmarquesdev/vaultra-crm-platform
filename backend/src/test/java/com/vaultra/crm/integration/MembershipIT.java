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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pessoa em várias empresas: um vínculo em cada, com perfil e situação próprios, e a troca de empresa sem novo login.
 * O que importa aqui é que, estando numa empresa, ela nunca veja nem altere nada da outra. O tempo real está em
 * {@link RealtimeIT}.
 */
class MembershipIT extends IntegrationTest {

    // ---------------------------------------------------------------- entrar na equipe com conta existente

    @Test
    void quemJaTemContaGanhaSoOVinculoEMantemASenha() {
        Session companyA = registerActiveTenant();
        Session companyB = registerActiveTenant();
        Session person = createMember(companyA, Role.VENDEDOR);

        Response added = api.post("/api/team", Map.of("name", "Nome Digitado Errado", "email",
                person.email().toUpperCase(), "password", "outra-senha-123", "role", "ATENDENTE"), companyB.accessToken());

        assertThat(added.status()).as(added.toString()).isEqualTo(201);
        assertThat(added.body().path("existingAccount").asBoolean()).isTrue();
        assertThat(added.body().path("member").path("id").asText()).isEqualTo(person.userId().toString());
        assertThat(added.body().path("member").path("name").asText()).isEqualTo("Membro VENDEDOR");
        assertThat(added.body().path("member").path("role").asText()).isEqualTo("ATENDENTE");
        assertThat(added.body().path("member").path("lastLoginAt").isNull()).isTrue();
        assertThat(jdbc.sql("select count(*) from users where lower(email) = lower(:email)")
                .param("email", person.email()).query(Long.class).single()).isEqualTo(1);

        assertThat(api.post("/api/auth/login", Map.of("email", person.email(), "password", "outra-senha-123"), null)
                .status()).isEqualTo(401);
        login(person.email());
    }

    @Test
    void contaNovaNaoVemMarcadaComoExistente() {
        Session admin = registerActiveTenant();

        Response added = api.post("/api/team", Map.of("name", "Pessoa Nova", "email", uniqueEmail("nova"),
                "password", PASSWORD, "role", "VENDEDOR"), admin.accessToken());

        assertThat(added.status()).isEqualTo(201);
        assertThat(added.body().path("existingAccount").asBoolean()).isFalse();
    }

    @Test
    void quemJaEstaNaEquipeNaoEntraDeNovo() {
        Session admin = registerActiveTenant();
        Session member = createMember(admin, Role.VENDEDOR);

        assertThat(addToTeam(admin, member.email(), Role.ATENDENTE).text("code")).isEqualTo("ALREADY_MEMBER");

        setActive(admin, member, false);
        Response inactive = addToTeam(admin, member.email(), Role.ATENDENTE);
        assertThat(inactive.status()).isEqualTo(409);
        assertThat(inactive.text("code")).isEqualTo("ALREADY_MEMBER");
    }

    @Test
    void cadaVinculoAtivoOcupaUmAssentoNaEmpresaDele() {
        Session companyA = registerActiveTenant();
        Session companyB = registerActiveTenant();
        Session person = createMember(companyA, Role.VENDEDOR);
        setSubscription(companyB.tenantId(), "ACTIVE", 1);

        assertThat(addToTeam(companyB, person.email(), Role.VENDEDOR).text("code")).isEqualTo("SEAT_LIMIT_REACHED");

        setSubscription(companyB.tenantId(), "ACTIVE", 2);
        assertThat(addToTeam(companyB, person.email(), Role.VENDEDOR).status()).isEqualTo(201);
        assertThat(seatsUsed(companyA)).isEqualTo(2);
        assertThat(seatsUsed(companyB)).isEqualTo(2);

        setActive(companyB, person, false);
        assertThat(seatsUsed(companyA)).isEqualTo(2);
        assertThat(seatsUsed(companyB)).isEqualTo(1);
    }

    @Test
    void empresaNaoMudaONomeDaPessoa() {
        Session companyA = registerActiveTenant();
        Session companyB = registerActiveTenant();
        Session person = createMember(companyA, Role.VENDEDOR);
        addToTeam(companyB, person.email(), Role.VENDEDOR);

        api.patch("/api/team/" + person.userId(), Map.of("name", "Renomeado pela empresa B"), companyB.accessToken());

        assertThat(api.get("/api/auth/me", person.accessToken()).text("name")).isEqualTo("Membro VENDEDOR");
    }

    // ---------------------------------------------------------------- login

    @Test
    void loginAbreAUltimaEmpresaUsada() {
        Session companyA = registerActiveTenant();
        Session companyB = registerActiveTenant();
        Session person = createMember(companyA, Role.VENDEDOR);
        addToTeam(companyB, person.email(), Role.VENDEDOR);

        // Ser incluído em outra empresa não muda onde a pessoa entra.
        Session first = login(person.email());
        assertThat(first.tenantId()).isEqualTo(companyA.tenantId());

        switchTo(first, companyB.tenantId());
        assertThat(login(person.email()).tenantId()).isEqualTo(companyB.tenantId());
    }

    @Test
    void desativarNumaEmpresaNaoAfetaAOutra() {
        Session companyA = registerActiveTenant();
        Session companyB = registerActiveTenant();
        Session inA = createMember(companyA, Role.VENDEDOR);
        addToTeam(companyB, inA.email(), Role.VENDEDOR);
        Session inB = switchTo(login(inA.email()), companyB.tenantId());

        setActive(companyB, inA, false);

        assertThat(refresh(inB).status()).isEqualTo(401);
        assertThat(refresh(inA).status()).isEqualTo(200);
        Session again = login(inA.email());
        assertThat(again.tenantId()).isEqualTo(companyA.tenantId());
        assertThat(tenantIds(again)).containsExactly(companyA.tenantId());
    }

    @Test
    void quemSaiuDeUmaEmpresaEntraNaOutraComAMesmaConta() {
        Session companyA = registerActiveTenant();
        Session companyB = registerActiveTenant();
        Session person = createMember(companyA, Role.VENDEDOR);
        setActive(companyA, person, false);
        assertThat(api.post("/api/auth/login", Map.of("email", person.email(), "password", PASSWORD), null).status())
                .isEqualTo(401);

        assertThat(addToTeam(companyB, person.email(), Role.ADMIN_EMPRESA).status()).isEqualTo(201);

        Session session = login(person.email());
        assertThat(session.tenantId()).isEqualTo(companyB.tenantId());
        assertThat(session.role()).isEqualTo("ADMIN_EMPRESA");
    }

    // ---------------------------------------------------------------- troca de empresa

    @Test
    void cadastroDaEmpresaJaDevolveAEmpresaNaLista() {
        String email = uniqueEmail("nova");

        JsonNode user = api.post("/api/auth/register", Map.of("companyName", "Empresa Nova", "name", "Fulana",
                "email", email, "password", PASSWORD), null).body().path("user");

        assertThat(names(user.path("tenants"))).containsExactly("Empresa Nova");
        assertThat(user.path("tenants").get(0).path("role").asText()).isEqualTo("ADMIN_EMPRESA");
    }

    @Test
    void perfilListaAsEmpresasComOPerfilEmCadaUma() {
        Session companyA = registerActiveTenant();
        Session companyB = registerActiveTenant();
        registerActiveTenant();
        api.put("/api/settings/company", Map.of("city", "Campinas", "state", "SP"), companyB.accessToken());
        addToTeam(companyB, companyA.email(), Role.VENDEDOR);

        JsonNode tenants = api.get("/api/auth/me", companyA.accessToken()).body().path("tenants");

        assertThat(tenants.size()).isEqualTo(2);
        Map<String, JsonNode> byId = new HashMap<>();
        tenants.forEach(tenant -> byId.put(tenant.path("id").asText(), tenant));
        assertThat(byId.get(companyA.tenantId().toString()).path("role").asText()).isEqualTo("ADMIN_EMPRESA");
        JsonNode other = byId.get(companyB.tenantId().toString());
        assertThat(other.path("role").asText()).isEqualTo("VENDEDOR");
        assertThat(other.path("name").asText()).startsWith("Empresa ");
        assertThat(other.path("city").asText()).isEqualTo("Campinas");
        assertThat(other.path("state").asText()).isEqualTo("SP");
    }

    @Test
    void trocaDeEmpresaMudaOPerfilDeAcesso() {
        Session inA = registerActiveTenant();
        Session companyB = registerActiveTenant();
        addToTeam(companyB, inA.email(), Role.VENDEDOR);
        assertThat(api.get("/api/team", inA.accessToken()).status()).isEqualTo(200);

        Session inB = switchTo(inA, companyB.tenantId());

        assertThat(inB.userId()).isEqualTo(inA.userId());
        assertThat(inB.tenantId()).isEqualTo(companyB.tenantId());
        assertThat(inB.role()).isEqualTo("VENDEDOR");
        assertThat(api.get("/api/team", inB.accessToken()).status()).isEqualTo(403);
        assertThat(api.get("/api/auth/me", inB.accessToken()).text("role")).isEqualTo("VENDEDOR");
    }

    @Test
    void estandoNumaEmpresaNaoVeNemAlteraDadosDaOutra() {
        Session inA = registerActiveTenant();
        Session companyB = registerActiveTenant();
        addToTeam(companyB, inA.email(), Role.ADMIN_EMPRESA);
        UUID leadA = createLead(inA, "Lead Alfa", null);
        String dealA = api.post("/api/deals", Map.of("title", "Negócio Alfa", "leadId", leadA, "value", 100),
                inA.accessToken()).text("id");
        String taskA = api.post("/api/follow-ups", Map.of("title", "Tarefa Alfa", "leadId", leadA,
                "dueAt", Instant.now().minus(Duration.ofHours(1)).toString()), inA.accessToken()).text("id");

        Session inB = switchTo(inA, companyB.tenantId());
        UUID leadB = createLead(inB, "Lead Beta", null);

        assertThat(names(api.get("/api/leads", inB.accessToken()).body().path("content"))).containsExactly("Lead Beta");
        assertThat(api.get("/api/leads/" + leadA, inB.accessToken()).status()).isEqualTo(404);
        assertThat(api.put("/api/leads/" + leadA, Map.of("name", "X", "source", "OTHER"), inB.accessToken()).status())
                .isEqualTo(404);
        assertThat(api.get("/api/deals/" + dealA, inB.accessToken()).status()).isEqualTo(404);
        assertThat(api.get("/api/deals", inB.accessToken()).body().size()).isZero();
        assertThat(api.delete("/api/follow-ups/" + taskA, inB.accessToken()).status()).isEqualTo(404);
        assertThat(api.get("/api/navigation/counts", inB.accessToken()).body().path("overdueFollowUps").asInt()).isZero();
        assertThat(api.get("/api/search?q=Alfa", inB.accessToken()).body().path("leads").size()).isZero();

        JsonNode dashboard = api.get("/api/dashboard", inB.accessToken()).body();
        assertThat(dashboard.path("totalLeads").asInt()).isEqualTo(1);
        dashboard.path("team").forEach(member -> {
            if (member.path("userId").asText().equals(inA.userId().toString())) {
                assertThat(member.path("leads").asInt()).isEqualTo(1);
                assertThat(member.path("openDeals").asInt()).isZero();
                assertThat(member.path("pendingFollowUps").asInt()).isZero();
            }
        });

        // De volta à primeira, vale o mesmo no outro sentido.
        Session backInA = switchTo(inB, inA.tenantId());
        assertThat(names(api.get("/api/leads", backInA.accessToken()).body().path("content")))
                .containsExactly("Lead Alfa");
        assertThat(api.get("/api/leads/" + leadB, backInA.accessToken()).status()).isEqualTo(404);
    }

    @Test
    void notificacoesSaoSeparadasPorEmpresa() {
        Session companyA = registerActiveTenant();
        Session companyB = registerActiveTenant();
        Session inA = createMember(companyA, Role.VENDEDOR);
        addToTeam(companyB, inA.email(), Role.VENDEDOR);
        api.post("/api/leads", Map.of("name", "Lead de A", "source", "OTHER", "ownerId", inA.userId()),
                companyA.accessToken());
        assertThat(unread(inA)).isEqualTo(1);
        String notificationA = api.get("/api/notifications", inA.accessToken()).body().path("content").get(0)
                .path("id").asText();

        Session inB = switchTo(login(inA.email()), companyB.tenantId());

        assertThat(unread(inB)).isZero();
        assertThat(api.get("/api/notifications", inB.accessToken()).body().path("totalElements").asInt()).isZero();
        assertThat(api.post("/api/notifications/" + notificationA + "/read", null, inB.accessToken()).status())
                .isEqualTo(404);
        api.post("/api/notifications/read-all", null, inB.accessToken());
        assertThat(unread(inA)).as("marcar tudo como lido em B não mexe em A").isEqualTo(1);
    }

    @Test
    void trocaExigeVinculoAtivoENaoDerrubaASessaoAoRecusar() {
        Session person = registerActiveTenant();
        Session stranger = registerActiveTenant();
        Session former = registerActiveTenant();
        addToTeam(former, person.email(), Role.VENDEDOR);
        setActive(former, person, false);

        Response refused = requestSwitch(person, stranger.tenantId());
        assertThat(refused.status()).isEqualTo(404);
        assertThat(refused.text("code")).isEqualTo("TENANT_UNAVAILABLE");
        assertThat(requestSwitch(person, former.tenantId()).status()).isEqualTo(404);
        assertThat(requestSwitch(person, UUID.randomUUID()).status()).isEqualTo(404);

        assertThat(refresh(person).status()).isEqualTo(200);
    }

    @Test
    void trocaRevogaOTokenAnteriorEANovaSessaoContinuaNaNovaEmpresa() {
        Session inA = registerActiveTenant();
        Session companyB = registerActiveTenant();
        addToTeam(companyB, inA.email(), Role.VENDEDOR);

        Session inB = switchTo(inA, companyB.tenantId());

        assertThat(refresh(inA).status()).isEqualTo(401);
        assertThat(requestSwitch(inA, companyB.tenantId()).status()).isEqualTo(401);
        Response renewed = refresh(inB);
        assertThat(renewed.status()).isEqualTo(200);
        assertThat(renewed.body().path("user").path("tenant").path("id").asText())
                .isEqualTo(companyB.tenantId().toString());
        assertThat(api.post("/api/auth/switch-tenant", Map.of("refreshToken", "inexistente", "tenantId",
                companyB.tenantId()), null).status()).isEqualTo(401);
    }

    /** Um token vazado não pode sobreviver só porque a pessoa mudou de empresa depois dele. */
    @Test
    void reusoDeTokenAntigoEncerraAsSessoesEmTodasAsEmpresas() {
        Session inA = registerActiveTenant();
        Session companyB = registerActiveTenant();
        addToTeam(companyB, inA.email(), Role.VENDEDOR);
        Session inB = switchTo(inA, companyB.tenantId());
        jdbc.sql("update refresh_tokens set revoked_at = :past where user_id = :user and revoked_at is not null")
                .param("past", Timestamp.from(Instant.now().minus(Duration.ofMinutes(5))))
                .param("user", inA.userId())
                .update();

        assertThat(refresh(inA).status()).isEqualTo(401);

        assertThat(refresh(inB).status()).isEqualTo(401);
    }

    /** O cabeçalho é da empresa atual e a troca grava na nova: ele não pode interferir. */
    @Test
    void trocaIgnoraOAccessTokenEnviadoJunto() {
        Session inA = registerActiveTenant();
        Session companyB = registerActiveTenant();
        addToTeam(companyB, inA.email(), Role.VENDEDOR);

        Response switched = api.post("/api/auth/switch-tenant", Map.of("refreshToken", inA.refreshToken(),
                "tenantId", companyB.tenantId()), inA.accessToken());

        assertThat(switched.status()).as(switched.toString()).isEqualTo(200);
        assertThat(api.post("/api/auth/login", Map.of("email", companyB.email(), "password", PASSWORD),
                inA.accessToken()).status()).isEqualTo(200);
    }

    // ---------------------------------------------------------------- cargo

    @Test
    void cadaEmpresaGuardaOCargoDaPessoa() {
        Session inA = registerActiveTenant();
        Session companyB = registerActiveTenant();
        assertThat(jobTitle(inA)).as("opcional").isNull();

        Response own = api.patch("/api/team/" + inA.userId(), Map.of("jobTitle", " Gestora comercial "), inA.accessToken());
        assertThat(own.status()).as("o administrador define o próprio cargo").isEqualTo(200);
        Response added = api.post("/api/team", Map.of("name", "Ignorado", "email", inA.email(), "password", PASSWORD,
                "role", "VENDEDOR", "jobTitle", "Consultora associada"), companyB.accessToken());
        assertThat(added.body().path("member").path("jobTitle").asText()).isEqualTo("Consultora associada");

        assertThat(jobTitle(inA)).isEqualTo("Gestora comercial");
        assertThat(jobTitle(switchTo(inA, companyB.tenantId()))).isEqualTo("Consultora associada");
    }

    @Test
    void cargoSoMudaQuandoInformadoEVazioApaga() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        String path = "/api/team/" + seller.userId();
        api.patch(path, Map.of("jobTitle", "Consultor"), admin.accessToken());

        Response promoted = api.patch(path, Map.of("role", "ATENDENTE"), admin.accessToken());
        assertThat(promoted.text("jobTitle")).as("mudar o perfil não mexe no cargo").isEqualTo("Consultor");
        assertThat(api.patch(path, Map.of("jobTitle", "x".repeat(61)), admin.accessToken()).status()).isEqualTo(400);
        assertThat(api.patch(path, Map.of("jobTitle", "Dono"), seller.accessToken()).status()).isEqualTo(403);
        assertThat(jobTitle(seller)).isEqualTo("Consultor");

        assertThat(api.patch(path, Map.of("jobTitle", " "), admin.accessToken()).status()).isEqualTo(200);
        assertThat(jobTitle(seller)).isNull();
    }

    // ---------------------------------------------------------------- conta sem nenhuma empresa

    @Test
    void quemFicouSemEmpresaAbreAPropriaComAMesmaContaESenha() {
        Session admin = registerActiveTenant();
        Session person = createMember(admin, Role.VENDEDOR);
        setActive(admin, person, false);

        Response wrongPassword = register(person.email(), "outra-senha-123");
        assertThat(wrongPassword.status()).isEqualTo(409);
        assertThat(wrongPassword.text("code")).isEqualTo("EMAIL_IN_USE");

        Response created = register(person.email().toUpperCase(), PASSWORD);
        assertThat(created.status()).as(created.toString()).isEqualTo(201);
        JsonNode user = created.body().path("user");
        assertThat(user.path("id").asText()).isEqualTo(person.userId().toString());
        assertThat(user.path("name").asText()).as("vale o nome da conta").isEqualTo("Membro VENDEDOR");
        assertThat(user.path("role").asText()).isEqualTo("ADMIN_EMPRESA");
        assertThat(names(user.path("tenants"))).containsExactly("Empresa da pessoa");

        assertThat(login(person.email()).tenantId()).isNotEqualTo(admin.tenantId());
        assertThat(register(person.email(), PASSWORD).status()).as("agora ela participa de uma").isEqualTo(409);
    }

    @Test
    void cadastroPublicoNaoAceitaQuemAindaParticipaDeAlgumaEmpresa() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);

        Response ofSeller = register(seller.email(), PASSWORD);
        Response ofAdmin = register(admin.email(), PASSWORD);

        assertThat(ofSeller.text("code")).isEqualTo("EMAIL_IN_USE");
        assertThat(ofAdmin.text("detail")).as("a resposta não revela a situação da conta")
                .isEqualTo(ofSeller.text("detail"))
                .isEqualTo(register(seller.email(), "outra-senha-123").text("detail"));
        assertThat(jdbc.sql("select count(*) from memberships where user_id = :user").param("user", seller.userId())
                .query(Integer.class).single()).isEqualTo(1);
    }

    // ---------------------------------------------------------------- criar outra empresa

    @Test
    void administradorCriaOutraEmpresaComAMesmaConta() {
        Session companyA = registerActiveTenant();
        createLead(companyA, "Lead da empresa A", null);

        Response created = requestNewTenant(companyA, Map.of("companyName", " Nova Consultoria ", "catalogPreset", "BPO"));

        assertThat(created.status()).as(created.toString()).isEqualTo(201);
        JsonNode user = created.body().path("user");
        assertThat(user.path("id").asText()).isEqualTo(companyA.userId().toString());
        assertThat(user.path("role").asText()).isEqualTo("ADMIN_EMPRESA");
        JsonNode tenant = user.path("tenant");
        assertThat(tenant.path("name").asText()).isEqualTo("Nova Consultoria");
        assertThat(tenant.path("subscriptionStatus").asText()).isEqualTo("INCOMPLETE");
        assertThat(tenant.path("seatLimit").asInt()).isEqualTo(3);
        assertThat(names(user.path("tenants"))).contains("Nova Consultoria").hasSize(2);

        UUID newTenantId = UUID.fromString(tenant.path("id").asText());
        setSubscription(newTenantId, "ACTIVE", 3);
        Session owner = login(companyA.email());
        assertThat(owner.tenantId()).as("o login abre a última empresa usada").isEqualTo(newTenantId);
        assertThat(api.get("/api/pipeline/stages", owner.accessToken()).body()).hasSize(5);
        assertThat(names(api.get("/api/catalog", owner.accessToken()).body())).contains("BPO financeiro");
        assertThat(api.get("/api/leads", owner.accessToken()).body().path("totalElements").asInt()).isZero();
        assertThat(names(api.get("/api/team", owner.accessToken()).body())).containsExactly("Admin Teste");
        assertThat(seatsUsed(owner)).isEqualTo(1);

        Session backInA = switchTo(owner, companyA.tenantId());
        assertThat(api.get("/api/leads", backInA.accessToken()).body().path("totalElements").asInt()).isEqualTo(1);
    }

    @Test
    void soOAdministradorDaEmpresaAtivaCriaOutra() {
        Session companyA = registerActiveTenant();
        Session adminOfB = registerActiveTenant();
        addToTeam(companyA, adminOfB.email(), Role.VENDEDOR);

        for (Role role : List.of(Role.VENDEDOR, Role.ATENDENTE)) {
            Session member = createMember(companyA, role);
            Response refused = requestNewTenant(member, Map.of("companyName", "Não deveria existir"));
            assertThat(refused.status()).as(role.name()).isEqualTo(403);
            assertThat(refused.text("code")).isEqualTo("FORBIDDEN");
            assertThat(refresh(member).status()).as("a recusa mantém a sessão").isEqualTo(200);
        }

        // Vale o perfil na empresa ativa, e não o que a pessoa tem em outra.
        Session sellerInA = switchTo(adminOfB, companyA.tenantId());
        assertThat(requestNewTenant(sellerInA, Map.of("companyName", "Não deveria existir")).status()).isEqualTo(403);
        Session backInB = switchTo(sellerInA, adminOfB.tenantId());
        assertThat(requestNewTenant(backInB, Map.of("companyName", "Terceira")).status()).isEqualTo(201);
        assertThat(jdbc.sql("select count(*) from tenants where name = 'Não deveria existir'").query(Integer.class)
                .single()).isZero();
    }

    @Test
    void criarEmpresaSubstituiASessaoAtual() {
        Session inA = registerActiveTenant();

        // O access token é da empresa atual e não pode prender a gravação a ela.
        Response created = api.post("/api/auth/create-tenant", Map.of("refreshToken", inA.refreshToken(),
                "companyName", "Segunda empresa"), inA.accessToken());

        assertThat(created.status()).as(created.toString()).isEqualTo(201);
        assertThat(refresh(inA).status()).isEqualTo(401);
        Response renewed = api.post("/api/auth/refresh", Map.of("refreshToken", created.text("refreshToken")), null);
        assertThat(renewed.status()).isEqualTo(200);
        assertThat(renewed.body().path("user").path("tenant").path("name").asText()).isEqualTo("Segunda empresa");
    }

    @Test
    void criarEmpresaNaoDependeDaAssinaturaDaAtual() {
        Session inA = registerTenant();
        setSubscription(inA.tenantId(), "CANCELED", 3);

        assertThat(requestNewTenant(inA, Map.of("companyName", "Recomeço")).status()).isEqualTo(201);
    }

    @Test
    void soUmaEmpresaAguardandoAtivacaoPorAdministrador() {
        Session inA = registerTenant();
        Session companyB = registerTenant();

        Response refused = requestNewTenant(inA, Map.of("companyName", "Não deveria existir"));
        assertThat(refused.status()).isEqualTo(409);
        assertThat(refused.text("code")).isEqualTo("PENDING_TENANT");

        setSubscription(inA.tenantId(), "ACTIVE", 3);
        setSubscription(companyB.tenantId(), "ACTIVE", 3);
        addToTeam(companyB, inA.email(), Role.VENDEDOR);
        setSubscription(companyB.tenantId(), "INCOMPLETE", 3);
        Response second = requestNewTenant(inA, Map.of("companyName", "Segunda"));
        assertThat(second.status()).as("a de outra pessoa não conta, e a recusa mantém a sessão").isEqualTo(201);

        // A segunda ainda não foi ativada: vale também a partir da primeira, que está em dia.
        Session backInA = switchTo(login(inA.email()), inA.tenantId());
        assertThat(requestNewTenant(backInA, Map.of("companyName", "Terceira")).text("code"))
                .isEqualTo("PENDING_TENANT");
        setSubscription(tenantIdOf(second), "ACTIVE", 3);
        assertThat(requestNewTenant(backInA, Map.of("companyName", "Terceira")).status()).isEqualTo(201);
    }

    @Test
    void dadosInvalidosNaoCriamEmpresaNemDerrubamASessao() {
        Session inA = registerActiveTenant();

        Response refused = requestNewTenant(inA, Map.of("companyName", " "));

        assertThat(refused.status()).isEqualTo(400);
        assertThat(refused.body().path("errors").has("companyName")).isTrue();
        assertThat(refresh(inA).status()).isEqualTo(200);
    }

    @Test
    void sessaoEncerradaNaoCriaEmpresa() {
        Session admin = registerActiveTenant();
        Session member = createMember(admin, Role.VENDEDOR);
        setActive(admin, member, false);

        Response refused = requestNewTenant(member, Map.of("companyName", "Não deveria existir"));

        assertThat(refused.status()).isEqualTo(401);
        assertThat(refused.text("code")).isEqualTo("INVALID_REFRESH_TOKEN");
        assertThat(api.post("/api/auth/create-tenant", Map.of("refreshToken", "inexistente", "companyName", "X"), null)
                .status()).isEqualTo(401);
        assertThat(jdbc.sql("select count(*) from memberships where user_id = :user").param("user", member.userId())
                .query(Integer.class).single()).isEqualTo(1);
    }

    // ---------------------------------------------------------------- sair da empresa

    @Test
    void quemSaiEntraNaOutraEmpresaELiberaOAssento() {
        Session companyA = registerActiveTenant();
        Session companyB = registerActiveTenant();
        Session inA = createMember(companyA, Role.VENDEDOR);
        addToTeam(companyB, inA.email(), Role.ATENDENTE);
        UUID lead = createLead(inA, "Lead de quem saiu", null);
        Session otherDevice = login(inA.email());

        // O access token é da empresa de que a pessoa sai e não pode prender a entrada na outra.
        Response left = api.post("/api/auth/leave-team", Map.of("refreshToken", inA.refreshToken()), inA.accessToken());

        assertThat(left.status()).as(left.toString()).isEqualTo(200);
        assertThat(tenantIdOf(left)).isEqualTo(companyB.tenantId());
        assertThat(left.body().path("user").path("role").asText()).isEqualTo("ATENDENTE");
        assertThat(left.body().path("user").path("tenants")).hasSize(1);
        assertThat(refresh(inA).status()).isEqualTo(401);
        assertThat(refresh(otherDevice).status()).as("as outras sessões nesta empresa também param").isEqualTo(401);
        assertThat(seatsUsed(companyA)).isEqualTo(1);
        assertThat(api.get("/api/leads/" + lead, companyA.accessToken()).body().path("owner").path("name").asText())
                .as("o histórico fica").isEqualTo("Membro VENDEDOR");

        setActive(companyA, inA, true);
        assertThat(tenantIds(login(inA.email()))).contains(companyA.tenantId());
    }

    @Test
    void quemSaiDaUnicaEmpresaFicaSemSessao() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        // Sair não depende da assinatura.
        setSubscription(admin.tenantId(), "CANCELED", 3);

        Response left = leaveTeam(seller);

        assertThat(left.status()).as(left.toString()).isEqualTo(204);
        assertThat(refresh(seller).status()).isEqualTo(401);
        assertThat(leaveTeam(seller).status()).isEqualTo(401);
        assertThat(api.post("/api/auth/login", Map.of("email", seller.email(), "password", PASSWORD), null).status())
                .isEqualTo(401);
        assertThat(register(seller.email(), PASSWORD).status()).as("ainda pode abrir a própria").isEqualTo(201);
    }

    @Test
    void oUnicoAdministradorNaoSai() {
        Session admin = registerActiveTenant();
        Session other = createMember(admin, Role.VENDEDOR);

        Response refused = leaveTeam(admin);
        assertThat(refused.status()).isEqualTo(409);
        assertThat(refused.text("code")).isEqualTo("LAST_ADMIN");
        assertThat(refresh(admin).status()).as("a recusa mantém a sessão").isEqualTo(200);

        api.patch("/api/team/" + other.userId(), Map.of("role", "ADMIN_EMPRESA"), admin.accessToken());
        assertThat(leaveTeam(login(admin.email())).status()).isEqualTo(204);
        assertThat(leaveTeam(login(other.email())).text("code")).isEqualTo("LAST_ADMIN");
    }

    @Test
    void doisAdministradoresSaindoAoMesmoTempoNaoDeixamAEmpresaSemNenhum() {
        for (int attempt = 0; attempt < 5; attempt++) {
            Session first = registerActiveTenant();
            Session second = createMember(first, Role.ADMIN_EMPRESA);

            List<Integer> statuses = Stream.of(first, second)
                    .map(admin -> CompletableFuture.supplyAsync(() -> leaveTeam(admin).status()))
                    .toList().stream()
                    .map(CompletableFuture::join)
                    .toList();

            assertThat(statuses).containsExactlyInAnyOrder(204, 409);
        }
    }

    // ---------------------------------------------------------------- responsáveis

    @Test
    void responsavelPrecisaTerVinculoAtivoNaEmpresa() {
        Session companyA = registerActiveTenant();
        Session companyB = registerActiveTenant();
        Session person = createMember(companyA, Role.VENDEDOR);

        assertThat(createLeadFor(companyB, person).status()).isEqualTo(404);

        addToTeam(companyB, person.email(), Role.VENDEDOR);
        assertThat(createLeadFor(companyB, person).status()).isEqualTo(201);

        // Continuar ativa em B não basta para receber registros em A.
        setActive(companyA, person, false);
        assertThat(createLeadFor(companyA, person).status()).isEqualTo(404);
        assertThat(names(api.get("/api/team/options", companyA.accessToken()).body())).containsExactly("Admin Teste");
        assertThat(names(api.get("/api/team/options", companyB.accessToken()).body()))
                .containsExactlyInAnyOrder("Admin Teste", "Membro VENDEDOR");
    }

    @Test
    void registroDeQuemSaiuDaEquipeContinuaMostrandoONome() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        UUID lead = createLead(seller, "Lead antigo", null);

        setActive(admin, seller, false);

        assertThat(api.get("/api/leads/" + lead, admin.accessToken()).body().path("owner").path("name").asText())
                .isEqualTo("Membro VENDEDOR");
    }

    // ---------------------------------------------------------------- apoio

    private Response register(String email, String password) {
        return api.post("/api/auth/register", Map.of("companyName", "Empresa da pessoa", "name", "Ignorado",
                "email", email, "password", password), null);
    }

    private Response addToTeam(Session admin, String email, Role role) {
        return api.post("/api/team", Map.of("name", "Ignorado", "email", email, "password", PASSWORD,
                "role", role.name()), admin.accessToken());
    }

    private void setActive(Session admin, Session member, boolean active) {
        assertThat(api.patch("/api/team/" + member.userId(), Map.of("active", active), admin.accessToken()).status())
                .isEqualTo(200);
    }

    private Response requestNewTenant(Session session, Map<String, Object> company) {
        Map<String, Object> body = new HashMap<>(company);
        body.put("refreshToken", session.refreshToken());
        return api.post("/api/auth/create-tenant", body, null);
    }

    private Response leaveTeam(Session session) {
        return api.post("/api/auth/leave-team", Map.of("refreshToken", session.refreshToken()), null);
    }

    private static UUID tenantIdOf(Response sessionResponse) {
        return UUID.fromString(sessionResponse.body().path("user").path("tenant").path("id").asText());
    }

    private Response refresh(Session session) {
        return api.post("/api/auth/refresh", Map.of("refreshToken", session.refreshToken()), null);
    }

    private Response createLeadFor(Session admin, Session owner) {
        return api.post("/api/leads", Map.of("name", "Lead", "source", "OTHER", "ownerId", owner.userId()),
                admin.accessToken());
    }

    /** O que a própria pessoa recebe no perfil, para o rodapé da barra lateral. */
    private String jobTitle(Session session) {
        return api.get("/api/auth/me", session.accessToken()).body().path("jobTitle").textValue();
    }

    private int seatsUsed(Session session) {
        return api.get("/api/billing/subscription", session.accessToken()).body().path("seatsUsed").asInt();
    }

    private int unread(Session session) {
        return api.get("/api/notifications/unread-count", session.accessToken()).body().path("unread").asInt();
    }

    private List<UUID> tenantIds(Session session) {
        List<UUID> ids = new ArrayList<>();
        api.get("/api/auth/me", session.accessToken()).body().path("tenants")
                .forEach(tenant -> ids.add(UUID.fromString(tenant.path("id").asText())));
        return ids;
    }

    private static List<String> names(JsonNode items) {
        List<String> names = new ArrayList<>();
        items.forEach(item -> names.add(item.path("name").asText()));
        return names;
    }
}
