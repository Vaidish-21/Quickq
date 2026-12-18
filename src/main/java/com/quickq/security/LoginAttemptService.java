package com.quickq.security;

import org.springframework.stereotype.Service;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Brute-force protection: after 5 wrong passwords for the same email from the same address,
 * further logins are refused for 15 minutes. Kept in memory (resets when the server restarts).
 */
@Service
public class LoginAttemptService {
    private static final int MAX_FAILURES = 5;
    private static final Duration LOCK = Duration.ofMinutes(15);
    private record Entry(int failures, Instant lockedUntil) {}
    private final ConcurrentHashMap<String, Entry> attempts = new ConcurrentHashMap<>();

    private static String key(String email, String ip) { return ip + "|" + email.trim().toLowerCase(); }

    public boolean isLocked(String email, String ip) {
        Entry e = attempts.get(key(email, ip));
        if (e == null || e.lockedUntil() == null) return false;
        if (Instant.now().isAfter(e.lockedUntil())) { attempts.remove(key(email, ip)); return false; }
        return true;
    }
    public void failed(String email, String ip) {
        attempts.merge(key(email, ip), new Entry(1, null), (old, n) -> {
            int f = old.failures() + 1;
            return new Entry(f, f >= MAX_FAILURES ? Instant.now().plus(LOCK) : null);
        });
        if (attempts.size() > 10_000) attempts.entrySet().removeIf(en -> en.getValue().lockedUntil() != null && Instant.now().isAfter(en.getValue().lockedUntil()));
    }
    public void succeeded(String email, String ip) { attempts.remove(key(email, ip)); }
}
