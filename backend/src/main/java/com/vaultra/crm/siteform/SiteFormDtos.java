package com.vaultra.crm.siteform;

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
}
