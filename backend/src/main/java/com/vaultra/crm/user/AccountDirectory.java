package com.vaultra.crm.user;

import com.vaultra.crm.common.Uf;
import com.vaultra.crm.tenant.Tenant;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Consultas sobre a pessoa que atravessam empresas, pelas funções SECURITY DEFINER das migrations (V8 em diante). Elas
 * devolvem só o necessário.
 */
@Component
public class AccountDirectory {

    private final JdbcClient jdbc;

    public AccountDirectory(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** O e-mail é único na plataforma: também responde se ele já está em uso. */
    public Optional<UUID> findUserIdByEmail(String email) {
        // A função devolve NULL quando não encontra: uma linha com valor nulo.
        return jdbc.sql("select app_user_of_email(:email)").param("email", email).query(UUID.class).list().stream()
                .filter(Objects::nonNull)
                .findFirst();
    }

    /** Conta que existe, mas não está ativa em nenhuma empresa. Vazio também quando o e-mail não tem conta. */
    public Optional<IdleAccount> findAccountWithoutTenant(String email) {
        return jdbc.sql("select user_id, password_hash from app_account_without_tenant(:email)")
                .param("email", email)
                .query((rs, rowNum) -> new IdleAccount(rs.getObject("user_id", UUID.class),
                        rs.getString("password_hash")))
                .optional();
    }

    /**
     * Empresas em que a pessoa tem vínculo ativo, em ordem alfabética. As excluídas só aparecem para os administradores
     * delas, que podem restaurá-las.
     *
     * @param userId sempre o de quem está autenticado, nunca um id vindo da requisição
     */
    public List<ActiveTenant> activeTenantsOf(UUID userId) {
        return jdbc.sql("select tenant_id, name, city, state, role, archived_at from app_active_tenants_of_user(:user)")
                .param("user", userId)
                .query((rs, rowNum) -> new ActiveTenant(rs.getObject("tenant_id", UUID.class), rs.getString("name"),
                        rs.getString("city"), rs.getString("state") == null ? null : Uf.valueOf(rs.getString("state")),
                        Role.valueOf(rs.getString("role")), purgeAt(rs.getTimestamp("archived_at"))))
                .list();
    }

    private static Instant purgeAt(Timestamp archivedAt) {
        return archivedAt == null ? null : Tenant.purgeAt(archivedAt.toInstant());
    }

    /** Empresas que a pessoa administra e cuja assinatura nunca foi ativada. */
    public long countPendingTenantsOf(UUID userId) {
        return jdbc.sql("select app_pending_tenants_of_admin(:user)").param("user", userId).query(Long.class).single();
    }

    /** @param passwordHash para conferir a senha antes de usar a conta; nunca sai da API */
    public record IdleAccount(UUID id, String passwordHash) {
    }

    /**
     * @param role    perfil da pessoa nessa empresa
     * @param purgeAt quando os dados serão apagados; nulo se a empresa não foi excluída
     */
    public record ActiveTenant(UUID id, String name, String city, Uf state, Role role, Instant purgeAt) {
    }
}
