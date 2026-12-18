package com.resumematch.api;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/** Janela fixa de um minuto por chave (o IP de quem chama). */
class RateLimiter {

    private static final long WINDOW_MS = 60_000;
    private static final int CLEANUP_AT = 10_000;

    private final int perMinute;
    private final LongSupplier clock;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    RateLimiter(int perMinute, LongSupplier clock) {
        this.perMinute = perMinute;
        this.clock = clock;
    }

    boolean tryAcquire(String key) {
        long now = clock.getAsLong();
        if (windows.size() > CLEANUP_AT) {
            windows.values().removeIf(w -> now - w.start >= WINDOW_MS);
        }
        Window window = windows.compute(key, (k, w) -> w == null || now - w.start >= WINDOW_MS
                ? new Window(now, 1)
                : new Window(w.start, w.count + 1));
        return window.count <= perMinute;
    }

    private record Window(long start, int count) {
    }
}
