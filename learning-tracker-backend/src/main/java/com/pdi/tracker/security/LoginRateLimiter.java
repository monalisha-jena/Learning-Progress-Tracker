package com.pdi.tracker.security;

import com.pdi.tracker.exception.TooManyRequestsException;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class LoginRateLimiter {

    private static final long WINDOW_MILLIS = 15 * 60 * 1000L;

    private final Map<String, Attempt> attempts = new ConcurrentHashMap<>();

    // ── Throws 429 once a key has too many recent failures ─
    public void assertNotBlocked(String key, int maxAttempts) {
        Attempt attempt = attempts.get(key);
        if (attempt == null) {
            return;
        }
        if (System.currentTimeMillis() - attempt.firstFailureAt > WINDOW_MILLIS) {
            attempts.remove(key);
            return;
        }
        if (attempt.count >= maxAttempts) {
            throw new TooManyRequestsException("Too many failed sign-in attempts. Please try again in a few minutes");
        }
    }

    public void recordFailure(String key) {
        long now = System.currentTimeMillis();
        attempts.compute(key, (k, existing) -> {
            if (existing == null || now - existing.firstFailureAt > WINDOW_MILLIS) {
                return new Attempt(now);
            }
            existing.count++;
            return existing;
        });
    }

    public void clear(String key) {
        attempts.remove(key);
    }

    private static class Attempt {
        private final long firstFailureAt;
        private int count = 1;

        private Attempt(long firstFailureAt) {
            this.firstFailureAt = firstFailureAt;
        }
    }
}