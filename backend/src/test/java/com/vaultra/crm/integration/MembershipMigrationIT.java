package com.vaultra.crm.integration;

import com.vaultra.crm.integration.support.TestDatabase;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;

import javax.sql.DataSource;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Migration V8 sobre um banco que já tem empresas: cada usuário ganha o vínculo com a empresa em que estava, com o
 * mesmo perfil e situação.
 */
class MembershipMigrationIT {

    @Test
    void usuariosAtuaisViramVinculosSemPerderNada() {
        DataSource database = TestDatabase.createEmptyDatabase("migracao_v8");
        JdbcClient jdbc = JdbcClient.create(database);
        Flyway.configure().dataSource(database).target("7").load().migrate();
        UUID tenant = UUID.randomUUID();
        UUID admin = UUID.randomUUID();
        UUID former = UUID.randomUUID();
        jdbc.sql("""
                        insert into tenants (id, name, subscription_status, created_at, updated_at)
                        values (:id, 'Empresa', 'ACTIVE', now(), now())
                        """).param("id", tenant).update();
        insertUser(jdbc, admin, tenant, "admin@teste.com", "ADMIN_EMPRESA", true);
        insertUser(jdbc, former, tenant, "saiu@teste.com", "VENDEDOR", false);

        Flyway.configure().dataSource(database).load().migrate();

        List<String> memberships = jdbc.sql("""
                        select u.email || ' ' || m.role || ' ' || m.active || ' ' || (m.last_login_at = '2026-01-02T10:00Z')
                               || ' ' || (m.created_at = '2026-01-01T10:00Z') || ' ' || u.password_hash
                        from memberships m join users u on u.id = m.user_id
                        where m.tenant_id = :tenant
                        order by u.email
                        """).param("tenant", tenant).query(String.class).list();
        assertThat(memberships).containsExactly(
                "admin@teste.com ADMIN_EMPRESA true true true hash",
                "saiu@teste.com VENDEDOR false true true hash");
        assertThat(jdbc.sql("select app_login_tenant_of_email('ADMIN@teste.com')").query(UUID.class).single())
                .isEqualTo(tenant);
        assertThat(jdbc.sql("select app_login_tenant_of_email('saiu@teste.com') is null").query(Boolean.class).single())
                .isTrue();
    }

    private static void insertUser(JdbcClient jdbc, UUID id, UUID tenant, String email, String role, boolean active) {
        jdbc.sql("""
                        insert into users (id, tenant_id, name, email, password_hash, role, active, last_login_at,
                                           created_at, updated_at)
                        values (:id, :tenant, 'Pessoa', :email, 'hash', :role, :active, '2026-01-02T10:00Z',
                                '2026-01-01T10:00Z', '2026-01-01T10:00Z')
                        """)
                .param("id", id)
                .param("tenant", tenant)
                .param("email", email)
                .param("role", role)
                .param("active", active)
                .update();
    }
}
