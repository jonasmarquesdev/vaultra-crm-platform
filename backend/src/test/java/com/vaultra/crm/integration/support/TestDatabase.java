package com.vaultra.crm.integration.support;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;

import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * PostgreSQL real (binários oficiais via Maven) iniciado uma única vez por JVM e compartilhado por todos os
 * testes de integração. Não depende de Docker.
 */
public final class TestDatabase {

    private static final EmbeddedPostgres POSTGRES = start();

    private TestDatabase() {
    }

    public static String jdbcUrl() {
        return POSTGRES.getJdbcUrl("postgres", "postgres");
    }

    private static EmbeddedPostgres start() {
        try {
            EmbeddedPostgres postgres = EmbeddedPostgres.builder().start();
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
