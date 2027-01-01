package com.vaultra.crm.common;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimiterTest {

    private static final Instant START = Instant.parse("2026-12-19T12:00:00Z");

    private final RateLimiter limiter = new RateLimiter(2, Duration.ofMinutes(10));

    @Test
    void recusaDepoisDoLimiteELiberaNaJanelaSeguinte() {
        assertThat(limiter.tryAcquire("a", START)).isTrue();
        assertThat(limiter.tryAcquire("a", START.plusSeconds(60))).isTrue();
        assertThat(limiter.tryAcquire("a", START.plusSeconds(599))).isFalse();

        assertThat(limiter.tryAcquire("a", START.plusSeconds(600))).isTrue();
    }

    @Test
    void cadaChaveTemAPropriaContagem() {
        limiter.tryAcquire("a", START);
        limiter.tryAcquire("a", START);

        assertThat(limiter.tryAcquire("a", START)).isFalse();
        assertThat(limiter.tryAcquire("b", START)).isTrue();
    }

    @Test
    void esqueceSoAsJanelasTerminadas() {
        limiter.tryAcquire("antiga", START);
        limiter.tryAcquire("atual", START.plusSeconds(300));

        limiter.forgetExpired(START.plusSeconds(600));

        assertThat(limiter.size()).isEqualTo(1);
    }
}
