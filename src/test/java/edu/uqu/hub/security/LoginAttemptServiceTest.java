package edu.uqu.hub.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class LoginAttemptServiceTest {

    /** A clock the test can move forward. */
    private static final class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-01-01T00:00:00Z");

        void advance(Duration d) {
            now = now.plus(d);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    @Test
    void locksAfterMaxFailuresAndUnlocksAfterTheLockPeriod() {
        MutableClock clock = new MutableClock();
        LoginAttemptService service = new LoginAttemptService(3, Duration.ofMinutes(15), clock);

        service.recordFailure("a@uqu.edu.sa");
        service.recordFailure("a@uqu.edu.sa");
        assertFalse(service.isBlocked("a@uqu.edu.sa"));
        service.recordFailure("a@uqu.edu.sa");
        assertTrue(service.isBlocked("a@uqu.edu.sa"));

        clock.advance(Duration.ofMinutes(16));
        assertFalse(service.isBlocked("a@uqu.edu.sa"));
    }

    @Test
    void successfulLoginResetsTheCounter() {
        LoginAttemptService service = new LoginAttemptService(3, Duration.ofMinutes(15), new MutableClock());
        service.recordFailure("b@uqu.edu.sa");
        service.recordFailure("b@uqu.edu.sa");
        service.recordSuccess("b@uqu.edu.sa");
        service.recordFailure("b@uqu.edu.sa");
        assertFalse(service.isBlocked("b@uqu.edu.sa"));
    }

    @Test
    void accountsAreTrackedIndependently() {
        LoginAttemptService service = new LoginAttemptService(2, Duration.ofMinutes(15), new MutableClock());
        service.recordFailure("c@uqu.edu.sa");
        service.recordFailure("c@uqu.edu.sa");
        assertTrue(service.isBlocked("c@uqu.edu.sa"));
        assertFalse(service.isBlocked("d@uqu.edu.sa"));
    }
}
