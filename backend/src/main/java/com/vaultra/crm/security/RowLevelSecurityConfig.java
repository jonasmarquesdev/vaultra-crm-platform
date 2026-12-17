package com.vaultra.crm.security;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.boot.autoconfigure.transaction.TransactionManagerCustomizers;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;

import java.util.List;

/**
 * Liga o Row-Level Security do PostgreSQL (migration V5) à aplicação: a empresa do JWT em cada transação e a
 * verificação, na inicialização, de que o usuário do banco realmente está sujeito às políticas.
 */
@Configuration(proxyBeanMethods = false)
public class RowLevelSecurityConfig {

    /** Substitui o JpaTransactionManager do Spring Boot, com o mesmo nome de bean e as mesmas customizações. */
    @Bean
    PlatformTransactionManager transactionManager(ObjectProvider<TransactionManagerCustomizers> customizers) {
        TenantTransactionManager transactionManager = new TenantTransactionManager();
        customizers.ifAvailable(customizer -> customizer.customize(transactionManager));
        return transactionManager;
    }

    /** Roda depois das migrations e antes de o servidor aceitar requisições: se falhar, a API não sobe. */
    @Bean
    SmartInitializingSingleton rowLevelSecurityVerification(JdbcClient jdbc) {
        return () -> verify(jdbc);
    }

    /**
     * Superusuários, papéis com BYPASSRLS e o dono das tabelas ignoram as políticas em silêncio. Nesses casos o
     * isolamento ficaria só na aplicação, então a inicialização é interrompida.
     */
    public static void verify(JdbcClient jdbc) {
        List<TableStatus> tables = jdbc.sql("""
                        select c.relname as name, row_security_active(c.oid) as active
                        from pg_class c
                        join pg_namespace n on n.oid = c.relnamespace
                        where n.nspname = current_schema() and c.relkind = 'r' and c.relrowsecurity
                        order by c.relname
                        """)
                .query((rs, rowNum) -> new TableStatus(rs.getString("name"), rs.getBoolean("active")))
                .list();
        if (tables.isEmpty()) {
            throw new IllegalStateException("Nenhuma tabela com Row-Level Security: a migration V5 não foi aplicada");
        }
        List<String> bypassed = tables.stream().filter(table -> !table.active()).map(TableStatus::name).toList();
        if (!bypassed.isEmpty()) {
            String user = jdbc.sql("select current_user").query(String.class).single();
            throw new IllegalStateException(("O usuário do banco \"%s\" ignora o Row-Level Security em %s. "
                    + "Conecte a API com o papel vaultra_app (DATABASE_USERNAME), que não é superusuário, não tem "
                    + "BYPASSRLS e não é dono das tabelas; as migrations usam o dono (FLYWAY_USERNAME). Ver README.")
                    .formatted(user, bypassed));
        }
    }

    private record TableStatus(String name, boolean active) {
    }
}
