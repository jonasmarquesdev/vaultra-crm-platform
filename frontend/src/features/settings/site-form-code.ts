/** Escapa texto da empresa (nome, serviços) para entrar no HTML do formulário. */
function escapeHtml(text: string): string {
  return text
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;");
}

type SiteFormCodeOptions = {
  submitUrl: string;
  companyName: string;
  interests: { id: string; name: string }[];
};

/**
 * HTML do formulário para colar no site da empresa. Não depende de nada de fora: estilo e script vão juntos, e tudo fica
 * sob a classe "vaultra-form" para não mexer no resto da página.
 *
 * - Sem linhas em branco, porque alguns editores de site as transformam em parágrafos no meio do código.
 * - O "action" e o "method" garantem que os dados nunca apareçam no endereço da página, mesmo se o script não rodar.
 * - O campo "website" é a armadilha para robôs: fica fora da tela, e quem o preenche é ignorado.
 */
export function siteFormCode({ submitUrl, companyName, interests }: SiteFormCodeOptions): string {
  const company = escapeHtml(companyName);
  const options = interests
    .map(({ id, name }) => `\n      <option value="${id}">${escapeHtml(name)}</option>`)
    .join("");
  const interestField =
    interests.length === 0
      ? ""
      : `
  <label>Interesse (opcional)
    <select name="interestId">
      <option value="">Selecione</option>${options}
    </select>
  </label>`;

  return `<!-- Formulário de contato · Vaultra CRM -->
<form class="vaultra-form" action="${submitUrl}" method="post">
  <label>Nome
    <input name="name" required maxlength="160" autocomplete="name">
  </label>
  <label>Telefone com DDD
    <input name="phone" type="tel" required maxlength="32" autocomplete="tel" placeholder="(11) 98888-7777">
  </label>
  <label>E-mail (opcional)
    <input name="email" type="email" maxlength="254" autocomplete="email">
  </label>${interestField}
  <label>Mensagem (opcional)
    <textarea name="message" rows="4" maxlength="2000"></textarea>
  </label>
  <label class="vaultra-consent">
    <input name="consent" type="checkbox" required>
    <span>Autorizo a ${company} a usar estes dados para entrar em contato comigo por telefone, WhatsApp ou e-mail.</span>
  </label>
  <div class="vaultra-trap" aria-hidden="true">
    <label>Deixe em branco <input name="website" tabindex="-1" autocomplete="off"></label>
  </div>
  <button type="submit">Enviar</button>
  <p class="vaultra-status" role="status"></p>
</form>
<style>
  /* Troque as cores do botão na linha abaixo. */
  .vaultra-form { --botao: #0b3b31; --texto-do-botao: #ffffff; }
  .vaultra-form { position: relative; display: grid; gap: 16px; max-width: 440px; overflow: hidden; padding: 3px; }
  .vaultra-form label { display: grid; gap: 6px; }
  .vaultra-form input, .vaultra-form select, .vaultra-form textarea {
    box-sizing: border-box; width: 100%; padding: 10px 12px; border: 1px solid #808b86; border-radius: 8px;
    background: #ffffff; color: #15201c; font: inherit;
  }
  .vaultra-form .vaultra-consent { grid-template-columns: auto 1fr; gap: 10px; align-items: start; font-size: 0.9em; }
  .vaultra-form .vaultra-consent input { width: auto; margin: 4px 0 0; }
  .vaultra-form .vaultra-trap { position: absolute; left: -9999px; }
  .vaultra-form button {
    padding: 12px 18px; border: 0; border-radius: 8px; background: var(--botao); color: var(--texto-do-botao);
    font: inherit; font-weight: 600; cursor: pointer;
  }
  .vaultra-form button:disabled { opacity: 0.6; cursor: default; }
  .vaultra-form .vaultra-status { margin: 0; }
  .vaultra-form .vaultra-status:empty { display: none; }
</style>
<script>
  document.querySelectorAll("form.vaultra-form:not([data-ready])").forEach(function (form) {
    form.dataset.ready = "true";
    var button = form.querySelector("button");
    var status = form.querySelector(".vaultra-status");
    form.addEventListener("submit", async function (event) {
      event.preventDefault();
      var data = Object.fromEntries(new FormData(form));
      data.consent = data.consent === "on";
      button.disabled = true;
      status.textContent = "Enviando...";
      try {
        var response = await fetch(form.getAttribute("action"), {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify(data)
        });
        if (response.ok) {
          form.reset();
          status.textContent = "Recebemos seu contato. Em breve falaremos com você.";
        } else {
          var problem = await response.json().catch(function () { return {}; });
          if (response.status === 403 || response.status === 404) {
            console.error("Formulário do site:", problem.detail);
            status.textContent = "Este formulário está fora do ar. Fale conosco por outro canal.";
          } else {
            status.textContent = problem.code === "VALIDATION_ERROR" || !problem.detail
              ? "Confira os dados e tente de novo."
              : problem.detail + ".";
          }
        }
      } catch (error) {
        status.textContent = "Não foi possível enviar. Confira sua conexão e tente de novo.";
      } finally {
        button.disabled = false;
      }
    });
  });
</script>`;
}
