package com.vaultra.crm.integration;

import com.vaultra.crm.auth.AuthService;
import com.vaultra.crm.integration.support.IntegrationTest;
import com.vaultra.crm.integration.support.Session;
import com.vaultra.crm.security.RowLevelSecurityConfig;
import com.vaultra.crm.security.TenantScope;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Segunda camada do isolamento entre empresas: o PostgreSQL (Row-Level Security, migration V5) esconde e recusa
 * linhas de outra empresa mesmo quando a consulta não filtra por {@code tenant_id}.
 * <p>
 * As consultas daqui usam a conexão da aplicação ({@code vaultra_app}) e, de propósito, não filtram pela empresa,
 * simulando um filtro esquecido no código.
 */
class RowLevelSecurityIT extends IntegrationTest {

    /** Conexão da aplicação, sujeita ao RLS (o {@code jdbc} herdado é de superusuário). */
    @Autowired
    private JdbcClient appJdbc;

    @Autowired
    private TransactionTemplate transactions;

    @Autowired
    private TenantScope tenantScope;

    @Autowired
    private AuthService authService;

    @Test
    void todaTabelaComTenantIdTemRlsEPolitica() {
        List<String> unprotected = jdbc.sql("""
                        select c.relname
                        from pg_class c
                        join pg_namespace n on n.oid = c.relnamespace
                        where n.nspname = 'public' and c.relkind = 'r'
                          and (c.relname in ('tenants', 'users') or exists (
                                select 1 from information_schema.columns col
                                where col.table_schema = 'public' and col.table_name = c.relname
                                  and col.column_name = 'tenant_id'))
                          and not (c.relrowsecurity and exists (
                                select 1 from pg_policies p where p.schemaname = 'public' and p.tablename = c.relname))
                        order by c.relname
                        """)
                .query(String.class)
                .list();

        assertThat(unprotected).as("tabelas com tenant_id sem RLS ou sem política").isEmpty();
    }

    @Test
    void consultaSemFiltroDeEmpresaSoEnxergaAEmpresaDaTransacao() {
        Session tenantA = registerActiveTenant();
        Session tenantB = registerActiveTenant();
        createLead(tenantA, "Lead da empresa A", null);
        createLead(tenantB, "Lead da empresa B", null);

        List<String> leads = transactions.execute(status -> {
            tenantScope.bind(tenantA.tenantId());
            return appJdbc.sql("select name from leads").query(String.class).list();
        });
        List<UUID> tenants = transactions.execute(status -> {
            tenantScope.bind(tenantA.tenantId());
            return appJdbc.sql("select id from tenants").query(UUID.class).list();
        });

        assertThat(leads).containsExactly("Lead da empresa A");
        assertThat(tenants).containsExactly(tenantA.tenantId());
    }

    @Test
    void semEmpresaDefinidaNenhumaLinhaAparece() {
        Session tenant = registerActiveTenant();
        createLead(tenant, "Lead qualquer", null);

        Long insideTransaction = transactions.execute(status ->
                appJdbc.sql("select count(*) from leads").query(Long.class).single());
        Long outsideTransaction = appJdbc.sql("select count(*) from users").query(Long.class).single();

        assertThat(insideTransaction).isZero();
        assertThat(outsideTransaction).isZero();
    }

    @Test
    void naoGravaNemAlteraLinhaDeOutraEmpresa() {
        Session tenantA = registerActiveTenant();
        Session tenantB = registerActiveTenant();
        UUID leadB = createLead(tenantB, "Lead da empresa B", null);

        assertThatThrownBy(() -> transactions.executeWithoutResult(status -> {
            tenantScope.bind(tenantA.tenantId());
            appJdbc.sql("""
                            insert into leads (id, tenant_id, name, source, status, created_at, updated_at)
                            values (gen_random_uuid(), :tenant, 'Intruso', 'OTHER', 'NEW', now(), now())
                            """)
                    .param("tenant", tenantB.tenantId())
                    .update();
        })).isInstanceOf(DataAccessException.class)
                .rootCause()
                // 42501: violação da política (a mensagem do PostgreSQL muda conforme o idioma do servidor).
                .isInstanceOfSatisfying(SQLException.class, e -> assertThat(e.getSQLState()).isEqualTo("42501"))
                .hasMessageContaining("\"leads\"");

        Integer updated = transactions.execute(status -> {
            tenantScope.bind(tenantA.tenantId());
            return appJdbc.sql("update leads set name = 'Invadido' where id = :id").param("id", leadB).update();
        });
        assertThat(updated).isZero();
        assertThat(jdbc.sql("select name from leads where id = :id").param("id", leadB).query(String.class).single())
                .isEqualTo("Lead da empresa B");
    }

    /** A identidade não tem empresa: quem a vê é quem tem vínculo com a pessoa, e nenhuma empresa a altera. */
    @Test
    void empresaSoVeAsPessoasDaPropriaEquipeENaoMudaAIdentidade() {
        Session tenantA = registerActiveTenant();
        Session tenantB = registerActiveTenant();

        List<UUID> people = transactions.execute(status -> {
            tenantScope.bind(tenantA.tenantId());
            return appJdbc.sql("select id from users").query(UUID.class).list();
        });
        Integer changed = transactions.execute(status -> {
            tenantScope.bind(tenantA.tenantId());
            return appJdbc.sql("update users set name = 'Invadido' where id in (:ids)")
                    .param("ids", List.of(tenantA.userId(), tenantB.userId())).update();
        });

        assertThat(people).containsExactly(tenantA.userId());
        assertThat(changed).isZero();
    }

    @Test
    void transacaoNaoTrocaDeEmpresa() {
        Session tenantA = registerActiveTenant();
        Session tenantB = registerActiveTenant();

        assertThatThrownBy(() -> transactions.executeWithoutResult(status -> {
            tenantScope.bind(tenantA.tenantId());
            tenantScope.bind(tenantB.tenantId());
        })).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void empresaNaoPassaParaATransacaoSeguinte() {
        Session tenant = registerActiveTenant();
        transactions.executeWithoutResult(status -> tenantScope.bind(tenant.tenantId()));

        // O pool reaproveita conexões: o set_config local não pode sobreviver ao commit em nenhuma delas.
        for (int i = 0; i < 10; i++) {
            Long visible = transactions.execute(status ->
                    appJdbc.sql("select count(*) from tenants").query(Long.class).single());
            assertThat(visible).isZero();
        }
    }

    @Test
    void limpezaAgendadaRemoveTokensExpiradosDeTodasAsEmpresas() {
        Session tenantA = registerActiveTenant();
        Session tenantB = registerActiveTenant();
        UUID expiredA = insertRefreshToken(tenantA, Instant.now().minus(Duration.ofDays(8)));
        UUID expiredB = insertRefreshToken(tenantB, Instant.now().minus(Duration.ofDays(8)));
        UUID recent = insertRefreshToken(tenantB, Instant.now().minus(Duration.ofDays(1)));

        authService.purgeExpiredRefreshTokens();

        List<UUID> remaining = jdbc.sql("select id from refresh_tokens where id in (:ids)")
                .param("ids", List.of(expiredA, expiredB, recent))
                .query(UUID.class)
                .list();
        assertThat(remaining).containsExactly(recent);
    }

    @Test
    void aplicacaoNaoSobeComUsuarioQueIgnoraORls() {
        // A aplicação subiu com vaultra_app; o superusuário ignora as políticas e é recusado.
        RowLevelSecurityConfig.verify(appJdbc);

        assertThatThrownBy(() -> RowLevelSecurityConfig.verify(jdbc))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("\"postgres\" ignora o Row-Level Security");
    }

    private UUID insertRefreshToken(Session session, Instant expiresAt) {
        UUID id = UUID.randomUUID();
        jdbc.sql("""
                        insert into refresh_tokens (id, user_id, tenant_id, token_hash, expires_at, created_at)
                        values (:id, :user, :tenant, :hash, :expiresAt, now())
                        """)
                .param("id", id)
                .param("user", session.userId())
                .param("tenant", session.tenantId())
                .param("hash", UUID.randomUUID().toString().replace("-", ""))
                .param("expiresAt", Timestamp.from(expiresAt))
                .update();
        return id;
    }
}
