package com.vaultra.crm.security;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Objects;
import java.util.UUID;

/**
 * Empresa da transação atual no PostgreSQL ({@code app.tenant_id}), lida pelas políticas de Row-Level Security
 * (migration V5). Sem empresa definida, as tabelas protegidas aparecem vazias e recusam gravações.
 * <p>
 * Em requisições autenticadas, a empresa vem do JWT e é definida sozinha no início de cada transação
 * ({@link TenantTransactionManager}). Fluxos sem JWT (login, refresh token, webhooks, formulário do site) descobrem a empresa com o
 * {@link TenantLookup} e chamam {@link #bind(UUID)} antes de ler ou gravar dados dela.
 */
@Component
public class TenantScope {

    /** {@code true}: o valor vale só até o fim da transação e nunca fica na conexão devolvida ao pool. */
    private static final String SET_TENANT_SQL = "select set_config('app.tenant_id', ?, true)";

    private final JdbcClient jdbc;

    public TenantScope(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Define a empresa da transação atual. Uma transação pertence a uma única empresa: trocar de empresa no meio
     * dela é recusado, para que alterações pendentes de uma empresa não sejam gravadas sob outra.
     */
    public void bind(UUID tenantId) {
        Objects.requireNonNull(tenantId, "tenantId");
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("A empresa só pode ser definida dentro de uma transação");
        }
        String current = jdbc.sql("select coalesce(current_setting('app.tenant_id', true), '')")
                .query(String.class)
                .single();
        if (current.equals(tenantId.toString())) {
            return;
        }
        if (!current.isEmpty()) {
            throw new IllegalStateException("A transação já pertence a outra empresa");
        }
        jdbc.sql(SET_TENANT_SQL).param(tenantId.toString()).query(String.class).single();
    }

    /** Usado no início da transação, quando o JdbcClient ainda não enxerga a conexão dela. */
    static void apply(Connection connection, UUID tenantId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SET_TENANT_SQL)) {
            statement.setString(1, tenantId.toString());
            statement.execute();
        }
    }
}
