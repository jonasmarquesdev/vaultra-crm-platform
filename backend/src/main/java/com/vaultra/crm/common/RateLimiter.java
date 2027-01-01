package com.vaultra.crm.common;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * Limita quantas vezes algo acontece por chave (um IP, um formulário) em janelas fixas de tempo. A contagem começa na
 * primeira tentativa de cada chave e fica só em memória: recomeça com a API e vale para uma única instância dela.
 */
public class RateLimiter {

    private record Window(Instant startedAt, int count) {
    }

    private final int limit;
    private final Duration duration;
    private final Map<String, Window> windows = new HashMap<>();

    public RateLimiter(int limit, Duration duration) {
        this.limit = limit;
        this.duration = duration;
    }

    /** @return falso se a chave já chegou ao limite na janela atual */
    public synchronized boolean tryAcquire(String key, Instant now) {
        Window current = windows.get(key);
        if (current == null || isOver(current, now)) {
            windows.put(key, new Window(now, 1));
            return true;
        }
        if (current.count() >= limit) {
            return false;
        }
        windows.put(key, new Window(current.startedAt(), current.count() + 1));
        return true;
    }

    /** Libera a memória das janelas que já terminaram. */
    public synchronized void forgetExpired(Instant now) {
        windows.values().removeIf(window -> isOver(window, now));
    }

    synchronized int size() {
        return windows.size();
    }

    private boolean isOver(Window window, Instant now) {
        return !now.isBefore(window.startedAt().plus(duration));
    }
}
