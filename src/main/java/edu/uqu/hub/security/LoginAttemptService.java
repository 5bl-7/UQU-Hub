package edu.uqu.hub.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Simple in-memory brute-force protection: after {@code maxFailures} consecutive failed sign-ins for the same
 * e-mail the account is locked for {@code lockDuration}. A successful sign-in clears the counter.
 * (State is per application instance; a shared store such as Redis would be needed for several instances.)
 */
@Component
public class LoginAttemptService {
    private static final int MAX_TRACKED_KEYS = 10_000;

    private static final class Entry {
        int failures;
        Instant lockedUntil;
    }

    private final int maxFailures;
    private final Duration lockDuration;
    private final Clock clock;
    private final ConcurrentMap<String, Entry> entries = new ConcurrentHashMap<>();

    @Autowired
    public LoginAttemptService(@Value("${uquhub.login.max-failures:5}") int maxFailures,
                               @Value("${uquhub.login.lock-minutes:15}") long lockMinutes) {
        this(maxFailures, Duration.ofMinutes(lockMinutes), Clock.systemUTC());
    }

    LoginAttemptService(int maxFailures, Duration lockDuration, Clock clock) {
        this.maxFailures = maxFailures;
        this.lockDuration = lockDuration;
        this.clock = clock;
    }

    public boolean isBlocked(String key) {
        Entry entry = entries.get(key);
        if (entry == null) {
            return false;
        }
        synchronized (entry) {
            if (entry.lockedUntil == null) {
                return false;
            }
            if (clock.instant().isBefore(entry.lockedUntil)) {
                return true;
            }
            entries.remove(key, entry); // lock has expired
            return false;
        }
    }

    public void recordFailure(String key) {
        if (entries.size() >= MAX_TRACKED_KEYS) {
            entries.clear(); // bound memory use if someone sprays random e-mail addresses
        }
        Entry entry = entries.computeIfAbsent(key, k -> new Entry());
        synchronized (entry) {
            Instant now = clock.instant();
            if (entry.lockedUntil != null && !now.isBefore(entry.lockedUntil)) {
                entry.failures = 0;
                entry.lockedUntil = null;
            }
            entry.failures++;
            if (entry.failures >= maxFailures) {
                entry.lockedUntil = now.plus(lockDuration);
            }
        }
    }

    public void recordSuccess(String key) {
        entries.remove(key);
    }
}
