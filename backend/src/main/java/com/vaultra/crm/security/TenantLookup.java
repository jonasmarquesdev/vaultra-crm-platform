package com.vaultra.crm.security;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Descobre a empresa dona de um identificador global (e-mail de login, refresh token, customer do Stripe, número
 * do WhatsApp, chave do formulário do site) antes de existir uma empresa na transação. Usa funções SECURITY DEFINER (migrations V5, V8 e V18), que
 * devolvem só o {@code tenant_id}: o restante do fluxo chama {@link TenantScope#bind(UUID)} e segue sujeito ao RLS.
 */
@Component
public class TenantLookup {

    private final JdbcClient jdbc;

    public TenantLookup(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Empresa que o login abre: a última usada entre as que a pessoa ainda pode entrar. */
    public Optional<UUID> byLoginEmail(String email) {
        return lookup("select app_login_tenant_of_email(:value)", email);
    }

    public Optional<UUID> byRefreshTokenHash(String tokenHash) {
        return lookup("select app_tenant_of_refresh_token(:value)", tokenHash);
    }

    public Optional<UUID> byStripeCustomer(String customerId) {
        return lookup("select app_tenant_of_stripe_customer(:value)", customerId);
    }

    public Optional<UUID> byWhatsAppPhoneNumberId(String phoneNumberId) {
        return lookup("select app_tenant_of_whatsapp_number(:value)", phoneNumberId);
    }

    public Optional<UUID> bySiteFormKey(String publicKey) {
        return lookup("select app_tenant_of_site_form(:value)", publicKey);
    }

    private Optional<UUID> lookup(String sql, String value) {
        if (value == null) {
            return Optional.empty();
        }
        // A função devolve NULL quando não encontra: uma linha com valor nulo.
        return jdbc.sql(sql).param("value", value).query(UUID.class).list().stream()
                .filter(Objects::nonNull)
                .findFirst();
    }
}
