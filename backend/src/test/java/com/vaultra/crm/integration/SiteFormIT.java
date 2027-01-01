package com.vaultra.crm.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.vaultra.crm.integration.support.Api.Response;
import com.vaultra.crm.integration.support.IntegrationTest;
import com.vaultra.crm.integration.support.Session;
import com.vaultra.crm.user.Role;
import org.junit.jupiter.api.Test;

import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Captura de leads pelo site: configuração por empresa, o que cada envio cria e quem é avisado, e o que é recusado
 * (domínio, formulário desligado, robô e excesso de envios). O aviso ao vivo está em {@link RealtimeIT}.
 */
class SiteFormIT extends IntegrationTest {

    private static final String SITE = "https://www.exemplo.com.br";

    // ---------------------------------------------------------------- configuração

    @Test
    void salvarCriaAChaveUmaVezEGuardaSoOsDominios() {
        Session admin = registerActiveTenant();
        assertThat(api.get("/api/settings/site-form", admin.accessToken()).status()).isEqualTo(204);

        Response created = configure(admin, true, "https://www.Exemplo.com.br/contato", "consórcio.com.br", "exemplo.com.br");

        assertThat(created.status()).as(created.toString()).isEqualTo(200);
        assertThat(created.body().path("domains")).isEqualTo(mapper.valueToTree(List.of("exemplo.com.br", "consórcio.com.br")));
        assertThat(created.text("submitUrl")).matches("https://api\\.teste\\.com/api/site/[0-9a-f]{32}/leads");

        Response changed = configure(admin, false, "outro.com.br");
        assertThat(changed.text("submitUrl")).as("o código que já está no site continua valendo")
                .isEqualTo(created.text("submitUrl"));
        assertThat(api.get("/api/settings/site-form", admin.accessToken()).body()).isEqualTo(changed.body());
    }

    @Test
    void recusaConfiguracaoSemDominioOuComDominioInvalido() {
        Session admin = registerActiveTenant();

        Response empty = configure(admin, true);
        assertThat(empty.status()).isEqualTo(400);
        assertThat(empty.body().path("errors").path("domains").asText()).isEqualTo("Informe o domínio do site");

        Response invalid = configure(admin, true, "exemplo.com.br", "meu site");
        assertThat(invalid.status()).isEqualTo(422);
        assertThat(invalid.text("code")).isEqualTo("INVALID_SITE_DOMAIN");
        assertThat(invalid.text("detail")).contains("\"meu site\"");
        assertThat(api.get("/api/settings/site-form", admin.accessToken()).status()).isEqualTo(204);
    }

    @Test
    void soOAdministradorConfiguraECadaEmpresaVeSoOSeu() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        Session otherCompany = registerActiveTenant();
        configure(admin, true, "exemplo.com.br");

        assertThat(api.get("/api/settings/site-form", seller.accessToken()).status()).isEqualTo(403);
        assertThat(configure(seller, true, "exemplo.com.br").status()).isEqualTo(403);
        assertThat(renewKey(seller).status()).isEqualTo(403);
        assertThat(api.get("/api/settings/site-form", otherCompany.accessToken()).status()).isEqualTo(204);
        assertThat(renewKey(otherCompany).status()).isEqualTo(404);
        assertThat(configure(otherCompany, true, "exemplo.com.br").status()).as("o mesmo site em duas empresas").isEqualTo(200);
    }

    @Test
    void chaveNovaInvalidaAAnterior() {
        Session admin = registerActiveTenant();
        String oldUrl = siteForm(admin);

        String newUrl = submitPath(renewKey(admin));

        assertThat(newUrl).isNotEqualTo(oldUrl);
        assertThat(submit(oldUrl, SITE, lead("Ana", uniquePhone())).text("code")).isEqualTo("SITE_FORM_UNAVAILABLE");
        assertThat(submit(newUrl, SITE, lead("Ana", uniquePhone())).status()).isEqualTo(204);
    }

    // ---------------------------------------------------------------- o lead

    @Test
    void envioCriaLeadSemResponsavelEAvisaSoOsAdministradores() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        String url = siteForm(admin);
        JsonNode interest = catalog(admin).get(0);

        Response sent = submit(url, SITE, with(lead("  Carla Nunes ", "(11) 98888-7777"),
                "email", "carla@exemplo.com", "interestId", interest.path("id").asText(), "message", " Quero uma reunião "));

        assertThat(sent.status()).as(sent.toString()).isEqualTo(204);
        JsonNode lead = onlyLead(seller);
        assertThat(lead.path("name").asText()).isEqualTo("Carla Nunes");
        assertThat(lead.path("phone").asText()).isEqualTo("5511988887777");
        assertThat(lead.path("email").asText()).isEqualTo("carla@exemplo.com");
        assertThat(lead.path("source").asText()).isEqualTo("WEBSITE");
        assertThat(lead.path("status").asText()).isEqualTo("NEW");
        assertThat(lead.path("owner").isNull()).isTrue();
        assertThat(lead.path("interest").path("name").asText()).isEqualTo(interest.path("name").asText());
        assertThat(lead.path("notes").isNull()).isTrue();
        assertThat(lead.path("lastContactAt").isNull()).isFalse();

        JsonNode entry = onlyEntry(seller, lead);
        assertThat(entry.path("source").asText()).isEqualTo("INTERACTION");
        assertThat(entry.path("type").asText()).isEqualTo("WEBSITE");
        assertThat(entry.path("author").isNull()).isTrue();
        assertThat(entry.path("summary").asText())
                .isEqualTo("Quero uma reunião\nInteresse: " + interest.path("name").asText());

        JsonNode notification = onlyNotification(admin);
        assertThat(notification.path("type").asText()).isEqualTo("LEAD_CREATED");
        assertThat(notification.path("subject").asText()).isEqualTo("Carla Nunes");
        assertThat(notification.path("detail").asText()).isEqualTo("Quero uma reunião");
        assertThat(notification.path("leadId")).isEqualTo(lead.path("id"));
        assertThat(notification.path("conversationId").isNull()).isTrue();
        assertThat(notifications(seller)).isEmpty();
    }

    @Test
    void soNomeTelefoneEAceiteBastam() {
        Session admin = registerActiveTenant();
        String url = siteForm(admin);

        assertThat(submit(url, SITE, with(lead("Davi", uniquePhone()), "email", "", "interestId", "", "message", " "))
                .status()).isEqualTo(204);

        JsonNode lead = onlyLead(admin);
        assertThat(lead.path("email").isNull()).isTrue();
        assertThat(lead.path("interest").isNull()).isTrue();
        assertThat(onlyEntry(admin, lead).path("summary").asText()).isEqualTo("Pediu contato, sem mensagem.");
        assertThat(onlyNotification(admin).path("detail").isNull()).isTrue();
    }

    /** Qualquer pessoa pode digitar o telefone de outra: o cadastro não muda, e a resposta não diz que ele existe. */
    @Test
    void telefoneQueJaELeadEntraNoHistoricoSemMudarOCadastroEAvisaOResponsavel() {
        Session admin = registerActiveTenant();
        Session seller = createMember(admin, Role.VENDEDOR);
        String url = siteForm(admin);
        String phone = uniquePhone();
        createLead(seller, "Elisa Prado", phone);
        JsonNode before = onlyLead(seller);

        Response sent = submit(url, SITE, with(lead("Elisa P.", phone), "email", "nova@exemplo.com", "message", "Voltei"));

        assertThat(sent.status()).isEqualTo(204);
        JsonNode after = onlyLead(admin);
        for (String field : List.of("id", "name", "email", "source", "owner", "updatedAt")) {
            assertThat(after.path(field)).as(field).isEqualTo(before.path(field));
        }
        assertThat(onlyEntry(admin, after).path("summary").asText())
                .isEqualTo("Voltei\nNome informado: Elisa P.\nE-mail informado: nova@exemplo.com");
        JsonNode notification = onlyNotification(seller);
        assertThat(notification.path("type").asText()).isEqualTo("LEAD_RETURNED");
        assertThat(notification.path("subject").asText()).isEqualTo("Elisa Prado");
        assertThat(notification.path("detail").asText()).isEqualTo("Voltei");
        assertThat(notifications(admin)).isEmpty();
    }

    @Test
    void cliqueDuploNaoCriaDoisLeads() {
        Session admin = registerActiveTenant();
        String url = siteForm(admin);
        Map<String, Object> form = lead("Fábio", uniquePhone());

        List<CompletableFuture<Response>> sent = IntStream.range(0, 4)
                .mapToObj(i -> CompletableFuture.supplyAsync(() -> submit(url, SITE, form))).toList();

        assertThat(sent).allSatisfy(response -> assertThat(response.join().status()).isEqualTo(204));
        assertThat(entries(admin, onlyLead(admin))).hasSize(4);
    }

    /** O código colado no site pode ser antigo. O lead vale mais do que o campo. */
    @Test
    void interesseQueNaoServeMaisNaoImpedeOLead() {
        Session admin = registerActiveTenant();
        Session otherCompany = registerActiveTenant();
        String url = siteForm(admin);
        JsonNode disabled = catalog(admin).get(1);
        String disabledName = disabled.path("name").asText();
        api.put("/api/catalog/" + disabled.path("id").asText(), Map.of("name", disabledName, "active", false),
                admin.accessToken());

        for (String interestId : List.of(disabled.path("id").asText(), catalog(otherCompany).get(0).path("id").asText(),
                "qualquer-coisa")) {
            assertThat(submit(url, SITE, with(lead("Lead", uniquePhone()), "interestId", interestId)).status())
                    .as(interestId).isEqualTo(204);
        }

        JsonNode leads = leads(admin);
        assertThat(leads).hasSize(3).allSatisfy(lead -> assertThat(lead.path("interest").isNull()).isTrue());
        assertThat(leads.findValuesAsText("id").stream()
                .map(id -> entries(admin, id).get(0).path("summary").asText()))
                .containsExactlyInAnyOrder("Pediu contato, sem mensagem.", "Pediu contato, sem mensagem.",
                        "Pediu contato, sem mensagem.\nInteresse: " + disabledName + " (desativado no catálogo)");
    }

    @Test
    void envioDoSiteNaoPodeSerRegistradoAMao() {
        Session admin = registerActiveTenant();
        UUID lead = createLead(admin, "Gil", null);

        Response refused = api.post("/api/leads/" + lead + "/interactions", Map.of("type", "WEBSITE", "summary", "Olá"),
                admin.accessToken());

        assertThat(refused.status()).isEqualTo(422);
        assertThat(refused.text("code")).isEqualTo("INTERACTION_TYPE_RESERVED");
    }

    // ---------------------------------------------------------------- empresa certa

    @Test
    void oLeadEntraSoNaEmpresaDaChaveMesmoComTokenDeOutra() {
        Session companyA = registerActiveTenant();
        Session companyB = registerActiveTenant();
        String phone = uniquePhone();
        createLead(companyB, "Já existe em B", phone);
        String url = siteForm(companyA);
        siteForm(companyB);

        Response sent = api.postRaw(url, toJson(lead("Helena", phone)), Map.of("Origin", SITE, "Content-Type",
                "application/json", "X-Forwarded-For", uniqueIp(), "Authorization", "Bearer " + companyB.accessToken()));

        assertThat(sent.status()).as(sent.toString()).isEqualTo(204);
        assertThat(onlyLead(companyA).path("name").asText()).isEqualTo("Helena");
        JsonNode inB = onlyLead(companyB);
        assertThat(inB.path("name").asText()).isEqualTo("Já existe em B");
        assertThat(entries(companyB, inB)).isEmpty();
    }

    /** Como no WhatsApp: quem está regularizando o pagamento não perde os contatos que chegam enquanto isso. */
    @Test
    void assinaturaInativaContinuaRecebendoEEmpresaExcluidaNao() {
        Session admin = registerActiveTenant();
        String url = siteForm(admin);
        setSubscription(admin.tenantId(), "CANCELED", 3);

        assertThat(submit(url, SITE, lead("Ivo", uniquePhone())).status()).isEqualTo(204);

        jdbc.sql("update tenants set archived_at = now() where id = :id").param("id", admin.tenantId()).update();
        assertUnavailable(submit(url, SITE, lead("Ivo", uniquePhone())));
        jdbc.sql("update tenants set archived_at = null where id = :id").param("id", admin.tenantId()).update();
        assertThat(submit(url, SITE, lead("Ivo", uniquePhone())).status()).as("restaurada").isEqualTo(204);
    }

    // ---------------------------------------------------------------- o que é recusado

    @Test
    void aceitaSoOsDominiosCadastrados() {
        Session admin = registerActiveTenant();
        String url = siteForm(admin);

        for (String allowed : List.of("https://exemplo.com.br", "https://www.exemplo.com.br", "http://exemplo.com.br:8080")) {
            assertThat(submit(url, allowed, lead("Lia", uniquePhone())).status()).as(allowed).isEqualTo(204);
        }
        for (String refused : Arrays.asList("https://outro.com.br", "https://lp.exemplo.com.br",
                "https://exemplo.com.br.golpe.com", "null", null)) {
            Response response = submit(url, refused, lead("Lia", uniquePhone()));
            assertThat(response.status()).as(refused).isEqualTo(403);
            assertThat(response.text("code")).isEqualTo("SITE_DOMAIN_NOT_ALLOWED");
        }
        assertThat(leads(admin)).hasSize(3);
    }

    @Test
    void formularioDesligadoOuInexistenteNaoRecebe() {
        Session admin = registerActiveTenant();
        String url = siteForm(admin);
        configure(admin, false, "exemplo.com.br");

        assertUnavailable(submit(url, SITE, lead("Mia", uniquePhone())));
        assertUnavailable(submit("/api/site/" + "0".repeat(32) + "/leads", SITE, lead("Mia", uniquePhone())));
        assertThat(leads(admin)).isEmpty();
    }

    @Test
    void confereOsCampos() {
        Session admin = registerActiveTenant();
        String url = siteForm(admin);

        Response noConsent = submit(url, SITE, with(lead("Noel", uniquePhone()), "consent", false));
        assertThat(noConsent.status()).isEqualTo(400);
        assertThat(noConsent.body().path("errors").path("consent").asText()).isEqualTo("É preciso aceitar o contato");
        Map<String, Object> missing = lead("Noel", uniquePhone());
        missing.remove("consent");
        assertThat(submit(url, SITE, missing).status()).isEqualTo(400);

        assertThat(submit(url, SITE, lead(" ", uniquePhone())).body().path("errors").has("name")).isTrue();
        assertThat(submit(url, SITE, with(lead("Noel", uniquePhone()), "email", "noel")).body().path("errors").has("email"))
                .isTrue();
        Response noAreaCode = submit(url, SITE, lead("Noel", "98888-7777"));
        assertThat(noAreaCode.status()).isEqualTo(400);
        assertThat(noAreaCode.text("code")).isEqualTo("INVALID_PHONE");
        assertThat(leads(admin)).isEmpty();
    }

    @Test
    void roboQuePreencheOCampoArmadilhaERecebidoEIgnorado() {
        Session admin = registerActiveTenant();
        String url = siteForm(admin);

        assertThat(submit(url, SITE, with(lead("Robô", uniquePhone()), "website", "http://spam.example")).status())
                .isEqualTo(204);

        assertThat(leads(admin)).isEmpty();
        assertThat(notifications(admin)).isEmpty();
    }

    @Test
    void limitaOsEnviosDoMesmoIpEmQualquerFormulario() {
        Session companyA = registerActiveTenant();
        Session companyB = registerActiveTenant();
        String urlA = siteForm(companyA);
        String urlB = siteForm(companyB);
        String ip = uniqueIp();
        for (int i = 0; i < 5; i++) {
            assertThat(submit(i % 2 == 0 ? urlA : urlB, SITE, ip, lead("Olga", uniquePhone())).status()).isEqualTo(204);
        }

        Response refused = submit(urlA, SITE, ip, lead("Olga", uniquePhone()));

        assertThat(refused.status()).isEqualTo(429);
        assertThat(refused.text("code")).isEqualTo("TOO_MANY_SUBMISSIONS");
        assertThat(submit(urlA, SITE, lead("Olga", uniquePhone())).status()).as("de outro IP").isEqualTo(204);
    }

    @Test
    void limitaOsEnviosDoMesmoFormularioDeQualquerIp() {
        Session admin = registerActiveTenant();
        Session otherCompany = registerActiveTenant();
        String url = siteForm(admin);
        String phone = uniquePhone();
        for (int i = 0; i < 60; i++) {
            assertThat(submit(url, SITE, lead("Paulo", phone)).status()).isEqualTo(204);
        }

        assertThat(submit(url, SITE, lead("Paulo", phone)).status()).isEqualTo(429);
        assertThat(submit(siteForm(otherCompany), SITE, lead("Paulo", phone)).status()).isEqualTo(204);
    }

    // ---------------------------------------------------------------- navegador

    /** A página é de outro domínio: sem estes cabeçalhos, o navegador nem chega a enviar. */
    @Test
    void oNavegadorPodeEnviarDeQualquerSiteMasSoParaOFormulario() throws Exception {
        HttpResponse<Void> form = preflight(siteForm(registerActiveTenant()));
        HttpResponse<Void> leads = preflight("/api/leads");

        assertThat(form.statusCode()).isEqualTo(200);
        assertThat(form.headers().firstValue("Access-Control-Allow-Origin")).contains("*");
        assertThat(form.headers().firstValue("Access-Control-Allow-Credentials")).isEmpty();
        assertThat(leads.statusCode()).isEqualTo(403);
    }

    private HttpResponse<Void> preflight(String path) throws Exception {
        return api.httpClient().send(HttpRequest.newBuilder(api.uri(path))
                .method("OPTIONS", HttpRequest.BodyPublishers.noBody())
                .header("Origin", SITE)
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "content-type")
                .build(), HttpResponse.BodyHandlers.discarding());
    }

    // ---------------------------------------------------------------- apoio

    /** Liga o formulário para exemplo.com.br e devolve o caminho que recebe os envios. */
    private String siteForm(Session admin) {
        return submitPath(configure(admin, true, "exemplo.com.br"));
    }

    private static String submitPath(Response settings) {
        assertThat(settings.status()).as(settings.toString()).isEqualTo(200);
        return settings.text("submitUrl").substring("https://api.teste.com".length());
    }

    private Response configure(Session session, boolean active, String... domains) {
        return api.put("/api/settings/site-form", Map.of("domains", domains, "active", active), session.accessToken());
    }

    private Response renewKey(Session session) {
        return api.post("/api/settings/site-form/key", null, session.accessToken());
    }

    private static Map<String, Object> lead(String name, String phone) {
        return new HashMap<>(Map.of("name", name, "phone", phone, "consent", true));
    }

    private static Map<String, Object> with(Map<String, Object> form, Object... fields) {
        for (int i = 0; i < fields.length; i += 2) {
            form.put((String) fields[i], fields[i + 1]);
        }
        return form;
    }

    private Response submit(String url, String origin, Map<String, Object> form) {
        return submit(url, origin, uniqueIp(), form);
    }

    private Response submit(String url, String origin, String ip, Map<String, Object> form) {
        Map<String, String> headers = new HashMap<>(Map.of("Content-Type", "application/json", "X-Forwarded-For", ip));
        if (origin != null) {
            headers.put("Origin", origin);
        }
        return api.postRaw(url, toJson(form), headers);
    }

    /** Cada envio vem de um visitante diferente, menos quando o teste é sobre isso. */
    private static String uniqueIp() {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        return "10." + random.nextInt(256) + "." + random.nextInt(256) + "." + random.nextInt(256);
    }

    private static void assertUnavailable(Response response) {
        assertThat(response.status()).isEqualTo(404);
        assertThat(response.text("code")).isEqualTo("SITE_FORM_UNAVAILABLE");
    }

    private JsonNode leads(Session session) {
        return api.get("/api/leads?size=50", session.accessToken()).body().path("content");
    }

    private JsonNode onlyLead(Session session) {
        JsonNode leads = leads(session);
        assertThat(leads).hasSize(1);
        return leads.get(0);
    }

    private JsonNode entries(Session session, JsonNode lead) {
        return entries(session, lead.path("id").asText());
    }

    private JsonNode entries(Session session, String leadId) {
        return api.get("/api/leads/" + leadId + "/timeline", session.accessToken()).body();
    }

    private JsonNode onlyEntry(Session session, JsonNode lead) {
        JsonNode entries = entries(session, lead);
        assertThat(entries).hasSize(1);
        return entries.get(0);
    }

    private JsonNode catalog(Session session) {
        return api.get("/api/catalog", session.accessToken()).body();
    }

    private JsonNode notifications(Session session) {
        return api.get("/api/notifications", session.accessToken()).body().path("content");
    }

    private JsonNode onlyNotification(Session session) {
        JsonNode notifications = notifications(session);
        assertThat(notifications).hasSize(1);
        return notifications.get(0);
    }
}
