package tech.aurasoftware.peeklib.event;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CooldownTest {

    private static final class TestClock extends Clock {
        private Instant now = Instant.parse("2026-11-11T12:00:00Z");

        void advance(long seconds) {
            now = now.plusSeconds(seconds);
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.of("UTC");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }

    private final TestClock clock = new TestClock();
    private final Cooldown cooldown = Cooldown.of(Duration.ofSeconds(15), clock);

    @Test
    void reportsAKeyOnceWhenItsCooldownRunsOut() {
        cooldown.set("a");
        assertEquals(Set.of(), cooldown.sweepExpired());

        clock.advance(16);
        assertEquals(Set.of("a"), cooldown.sweepExpired());
        assertEquals(Set.of(), cooldown.sweepExpired());
        assertFalse(cooldown.isOnCooldown("a"));
    }

    @Test
    void doesNotReportResetOrClearedKeys() {
        cooldown.set("a");
        cooldown.set("b");
        cooldown.set("c");
        cooldown.reset("a");
        clock.advance(16);
        assertEquals(Set.of("b", "c"), cooldown.sweepExpired());

        cooldown.set("d");
        cooldown.clear();
        clock.advance(16);
        assertEquals(Set.of(), cooldown.sweepExpired());
    }

    @Test
    void doesNotReportAKeySetAgainBeforeTheSweep() {
        cooldown.sweepExpired();
        cooldown.set("a");
        clock.advance(16);
        cooldown.set("a");
        assertEquals(Set.of(), cooldown.sweepExpired());
        assertTrue(cooldown.isOnCooldown("a"));
    }

    @Test
    void aReadBetweenSweepsDoesNotSwallowTheExpiry() {
        cooldown.sweepExpired();
        cooldown.set("a");
        clock.advance(16);

        assertFalse(cooldown.isOnCooldown("a"));
        assertEquals(Duration.ZERO, cooldown.getRemaining("a"));
        assertEquals(Set.of("a"), cooldown.sweepExpired());
    }

    @Test
    void readsStillCountDown() {
        cooldown.set("a");
        clock.advance(5);
        assertTrue(cooldown.isOnCooldown("a"));
        assertEquals(Duration.ofSeconds(10), cooldown.getRemaining("a"));
        assertEquals(Duration.ZERO, cooldown.getRemaining("never-set"));
    }
}
