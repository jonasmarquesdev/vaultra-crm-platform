package com.vaultra.crm.integration.support;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.springframework.jdbc.core.simple.JdbcClient;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * PostgreSQL real (binários oficiais via Maven) iniciado uma única vez por JVM e compartilhado por todos os
 * testes de integração. Não depende de Docker.
 * <p>
 * Como em produção, as migrations rodam com o dono das tabelas ({@code postgres}) e a API conecta com o papel
 * {@code vaultra_app}, sujeito ao Row-Level Security. O papel é criado aqui, antes de a aplicação subir.
 */
public final class TestDatabase {

    public static final String APP_USER = "vaultra_app";
    public static final String APP_PASSWORD = "vaultra_app";
    public static final String ADMIN_USER = "postgres";

    private static final EmbeddedPostgres POSTGRES = start();

    private TestDatabase() {
    }

    /** Sem usuário na URL: no driver do PostgreSQL ele teria prioridade sobre o usuário configurado. */
    public static String jdbcUrl() {
        return "jdbc:postgresql://localhost:" + POSTGRES.getPort() + "/postgres";
    }

    /** Banco vazio no mesmo servidor, para testar as migrations sem mexer no da aplicação. */
    public static DataSource createEmptyDatabase(String name) {
        adminJdbc().sql("create database " + name).update();
        return POSTGRES.getDatabase(ADMIN_USER, name);
    }

    /** Superusuário: ignora o RLS. Só para preparar cenários e conferir o banco nos testes. */
    public static JdbcClient adminJdbc() {
        return JdbcClient.create(POSTGRES.getPostgresDatabase());
    }

    private static EmbeddedPostgres start() {
        try {
            EmbeddedPostgres postgres = EmbeddedPostgres.builder().start();
            JdbcClient.create(postgres.getPostgresDatabase())
                    .sql("create role " + APP_USER + " login password '" + APP_PASSWORD + "'")
                    .update();
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try {
                    postgres.close();
                } catch (IOException ignored) {
                    // a JVM já está encerrando
                }
            }));
            return postgres;
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao iniciar o PostgreSQL embutido", e);
        }
    }
}
