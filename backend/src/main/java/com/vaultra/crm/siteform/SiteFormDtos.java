package com.vaultra.crm.siteform;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class SiteFormDtos {

    private SiteFormDtos() {
    }

    /** @param domains endereços dos sites, como a pessoa digitou; são gravados só com o domínio, sem repetir. */
    public record SiteFormRequest(
            @NotEmpty(message = "Informe o domínio do site")
            @Size(max = 10, message = "Informe no máximo 10 domínios")
            List<@NotBlank @Size(max = 300) String> domains,
            @NotNull Boolean active
    ) {
    }

    /** @param submitUrl endereço que recebe os envios, com a chave da empresa. Vai no código do formulário. */
    public record SiteFormResponse(List<String> domains, boolean active, String submitUrl) {

        static SiteFormResponse of(SiteForm form, String publicApiUrl) {
            return new SiteFormResponse(form.getAllowedDomains().stream().map(SiteDomains::display).toList(),
                    form.isActive(), publicApiUrl + "/api/site/" + form.getPublicKey() + "/leads");
        }
    }

    /**
     * Envio do formulário do site.
     *
     * @param interestId item do catálogo escolhido. É texto porque o código do site pode estar desatualizado: um valor
     *                   que não serve mais é ignorado, e o lead entra do mesmo jeito.
     * @param consent    aceite de contato, obrigatório.
     * @param website    campo-armadilha, invisível na página. Só um robô o preenche.
     */
    public record SiteLeadRequest(
            @NotBlank @Size(max = 160) String name,
            @NotBlank @Size(max = 32) String phone,
            @Email @Size(max = 254) String email,
            @Size(max = 40) String interestId,
            @Size(max = 2000) String message,
            @NotNull(message = CONSENT_REQUIRED) @AssertTrue(message = CONSENT_REQUIRED) Boolean consent,
            String website
    ) {

        private static final String CONSENT_REQUIRED = "É preciso aceitar o contato";

        boolean fellIntoTrap() {
            return website != null && !website.isBlank();
        }
    }
}
