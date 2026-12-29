package com.kharcha.kharcha.common;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SimpleRateLimiterTest {

    private static final Duration MINUTE = Duration.ofMinutes(1);

    @Test
    void blocksTheRequestAfterTheLimit() {
        SimpleRateLimiter limiter = new SimpleRateLimiter();
        for (int i = 0; i < 3; i++) limiter.check("user:1", 3, MINUTE);

        assertThatThrownBy(() -> limiter.check("user:1", 3, MINUTE))
                .isInstanceOf(TooManyRequestsException.class);
    }

    @Test
    void keysAreIndependent() {
        SimpleRateLimiter limiter = new SimpleRateLimiter();
        for (int i = 0; i < 3; i++) limiter.check("user:1", 3, MINUTE);

        assertThatCode(() -> limiter.check("user:2", 3, MINUTE)).doesNotThrowAnyException();
    }

    @Test
    void theWindowSlides() throws Exception {
        SimpleRateLimiter limiter = new SimpleRateLimiter();
        Duration window = Duration.ofMillis(100);
        limiter.check("user:1", 1, window);
        assertThatThrownBy(() -> limiter.check("user:1", 1, window))
                .isInstanceOf(TooManyRequestsException.class);

        Thread.sleep(150);

        assertThatCode(() -> limiter.check("user:1", 1, window)).doesNotThrowAnyException();
    }
}
