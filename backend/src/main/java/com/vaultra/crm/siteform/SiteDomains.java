package com.vaultra.crm.siteform;

import com.vaultra.crm.common.exception.BusinessException;

import java.net.IDN;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Domínios dos sites da empresa, guardados sem {@code www.} e na forma que o navegador envia no cabeçalho
 * {@code Origin} (os com acento viram {@code xn--...}).
 */
final class SiteDomains {

    private static final int MAX_LENGTH = 253;
    /** Pelo menos duas partes ("exemplo.com"), sem hífen nas pontas de cada uma. */
    private static final Pattern DOMAIN = Pattern.compile(
            "(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z](?:[a-z0-9-]{0,61}[a-z0-9])");

    private SiteDomains() {
    }

    /** Aceita o endereço copiado do navegador: "https://www.Exemplo.com.br/contato" vira "exemplo.com.br". */
    static String parse(String typed) {
        String host = typed.trim().toLowerCase(Locale.ROOT)
                .replaceFirst("^https?://", "")
                .replaceFirst("[/?#].*$", "")
                .replaceFirst(":\\d+$", "")
                .replaceFirst("\\.$", "");
        try {
            String domain = withoutWww(IDN.toASCII(host));
            if (domain.length() <= MAX_LENGTH && DOMAIN.matcher(domain).matches()) {
                return domain;
            }
        } catch (IllegalArgumentException e) {
            // Parte vazia ou longa demais: cai no erro abaixo.
        }
        throw new BusinessException("INVALID_SITE_DOMAIN",
                "\"" + typed.trim() + "\" não é um domínio válido. Use o endereço do site, como exemplo.com.br");
    }

    /** Domínio da página que fez o envio. Vazio se o navegador não o informou (arquivo aberto do computador, robô). */
    static Optional<String> ofOrigin(String origin) {
        if (origin == null) {
            return Optional.empty();
        }
        try {
            return Optional.ofNullable(new URI(origin).getHost())
                    .map(host -> withoutWww(host.toLowerCase(Locale.ROOT)));
        } catch (URISyntaxException e) {
            return Optional.empty();
        }
    }

    /** Para mostrar: volta os acentos. */
    static String display(String domain) {
        return IDN.toUnicode(domain);
    }

    private static String withoutWww(String host) {
        return host.startsWith("www.") ? host.substring("www.".length()) : host;
    }
}
