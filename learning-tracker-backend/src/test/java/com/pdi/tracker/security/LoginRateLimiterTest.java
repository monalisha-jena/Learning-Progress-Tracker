package com.pdi.tracker.security;

import com.pdi.tracker.exception.TooManyRequestsException;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LoginRateLimiterTest {

    @Test
    void blocksAfterTooManyFailures_andClearsOnSuccess() {
        LoginRateLimiter limiter = new LoginRateLimiter();

        for (int i = 0; i < 5; i++) {
            limiter.assertNotBlocked("email:a@example.com", 5);
            limiter.recordFailure("email:a@example.com");
        }

        assertThrows(TooManyRequestsException.class,
                () -> limiter.assertNotBlocked("email:a@example.com", 5));

        limiter.clear("email:a@example.com");
        assertDoesNotThrow(() -> limiter.assertNotBlocked("email:a@example.com", 5));
    }

    @Test
    void failuresAreTrackedPerKey() {
        LoginRateLimiter limiter = new LoginRateLimiter();

        for (int i = 0; i < 5; i++) {
            limiter.recordFailure("email:a@example.com");
        }

        assertDoesNotThrow(() -> limiter.assertNotBlocked("email:b@example.com", 5));
    }
}