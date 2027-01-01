package com.vaultra.crm.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.List;

/**
 * Configurações da aplicação (prefixo {@code app}). Valores sensíveis vêm de variáveis de ambiente.
 *
 * @param publicApiUrl endereço da API visto de fora. Vai no código do formulário que as empresas colam no site.
 */
@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @Valid @NotNull Jwt jwt,
        @Valid @NotNull Cors cors,
        @Valid @NotNull Billing billing,
        @Valid @NotNull Stripe stripe,
        @Valid @NotNull WhatsApp whatsapp,
        @Valid @NotNull Encryption encryption,
        @NotBlank String publicApiUrl
) {

    public record Jwt(
            @NotBlank String secret,
            @NotBlank String issuer,
            @NotNull Duration accessTokenTtl,
            @NotNull Duration refreshTokenTtl
    ) {
    }

    public record Cors(@NotNull List<String> allowedOrigins) {
    }

    /**
     * @param enforceSubscription quando {@code false}, empresas sem assinatura ativa continuam usando a API
     *                            (útil em desenvolvimento local sem Stripe configurado).
     * @param defaultSeats        assentos iniciais por empresa (quantidade usada no Checkout).
     */
    public record Billing(boolean enforceSubscription, @Min(1) int defaultSeats, @NotBlank String defaultTimezone) {
    }

    public record Stripe(
            String secretKey,
            String webhookSecret,
            String priceId,
            @NotBlank String successUrl,
            @NotBlank String cancelUrl,
            @NotBlank String portalReturnUrl
    ) {
    }

    public record WhatsApp(
            @NotBlank String graphApiBaseUrl,
            @NotBlank String graphApiVersion,
            String verifyToken,
            String appSecret
    ) {
    }

    /**
     * @param key chave AES de 256 bits em Base64, usada para cifrar credenciais de integrações (ex.: token do WhatsApp).
     */
    public record Encryption(@NotBlank String key) {
    }
}
