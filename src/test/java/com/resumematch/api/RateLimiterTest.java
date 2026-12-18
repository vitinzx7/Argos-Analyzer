package com.resumematch.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;

class RateLimiterTest {

    private final AtomicLong now = new AtomicLong(0);
    private final RateLimiter limiter = new RateLimiter(2, now::get);

    @Test
    void barraDepoisDoLimiteNaMesmaJanela() {
        assertThat(limiter.tryAcquire("a")).isTrue();
        assertThat(limiter.tryAcquire("a")).isTrue();
        assertThat(limiter.tryAcquire("a")).isFalse();
        assertThat(limiter.tryAcquire("b")).isTrue();
    }

    @Test
    void liberaDeNovoNaJanelaSeguinte() {
        limiter.tryAcquire("a");
        limiter.tryAcquire("a");
        now.set(60_000);

        assertThat(limiter.tryAcquire("a")).isTrue();
    }
}
