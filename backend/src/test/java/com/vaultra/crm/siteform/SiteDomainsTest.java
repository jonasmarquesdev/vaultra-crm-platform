package com.vaultra.crm.siteform;

import com.vaultra.crm.common.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SiteDomainsTest {

    @ParameterizedTest
    @ValueSource(strings = {"exemplo.com.br", " Exemplo.com.BR ", "www.exemplo.com.br", "https://www.exemplo.com.br/contato?a=1",
            "http://exemplo.com.br:8080", "exemplo.com.br/", "exemplo.com.br."})
    void ficaSoComODominio(String typed) {
        assertThat(SiteDomains.parse(typed)).isEqualTo("exemplo.com.br");
    }

    @Test
    void dominioComAcentoFicaNaFormaDoNavegador() {
        String domain = SiteDomains.parse("https://consórcio.com.br");

        assertThat(domain).isEqualTo("xn--consrcio-y3a.com.br");
        assertThat(SiteDomains.display(domain)).isEqualTo("consórcio.com.br");
        assertThat(SiteDomains.ofOrigin("https://" + domain)).contains(domain);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "exemplo", "localhost", "meu site.com", "a@exemplo.com", "-exemplo.com", "exemplo..com",
            "ftp://exemplo.com", "10.0.0.1", "*.exemplo.com"})
    void recusaOQueNaoEDominio(String typed) {
        assertThatThrownBy(() -> SiteDomains.parse(typed)).isInstanceOf(BusinessException.class);
    }

    @Test
    void origemIgnoraProtocoloPortaEWww() {
        assertThat(SiteDomains.ofOrigin("http://WWW.exemplo.com.br:3000")).contains("exemplo.com.br");
        assertThat(SiteDomains.ofOrigin("https://lp.exemplo.com.br")).contains("lp.exemplo.com.br");
    }

    @Test
    void origemDesconhecidaFicaVazia() {
        assertThat(SiteDomains.ofOrigin(null)).isEmpty();
        assertThat(SiteDomains.ofOrigin("null")).isEmpty();
        assertThat(SiteDomains.ofOrigin("https://exem plo.com")).isEmpty();
    }
}
