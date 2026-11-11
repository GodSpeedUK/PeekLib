package tech.aurasoftware.peeklib.event;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class Cooldown {

    private final Duration duration;
    private final Clock clock;
    private final Map<String, Instant> cooldowns = new ConcurrentHashMap<>();

    // Once sweepExpired() is in use, an expired key stays until a sweep has reported it
    private volatile boolean swept;

    private Cooldown(Duration duration, Clock clock) {
        this.duration = duration;
        this.clock = clock;
    }

    public static Cooldown of(Duration duration) {
        return new Cooldown(duration, Clock.systemUTC());
    }

    static Cooldown of(Duration duration, Clock clock) {
        return new Cooldown(duration, clock);
    }

    public static Cooldown ofSeconds(long seconds) {
        return of(Duration.ofSeconds(seconds));
    }

    public static Cooldown ofMillis(long millis) {
        return of(Duration.ofMillis(millis));
    }

    public boolean isOnCooldown(String key) {
        Instant expiry = cooldowns.get(key);
        if (expiry == null) return false;
        if (clock.instant().isAfter(expiry)) {
            forget(key, expiry);
            return false;
        }
        return true;
    }

    public Duration getRemaining(String key) {
        Instant expiry = cooldowns.get(key);
        if (expiry == null) return Duration.ZERO;
        Duration remaining = Duration.between(clock.instant(), expiry);
        if (remaining.isNegative()) {
            forget(key, expiry);
            return Duration.ZERO;
        }
        return remaining;
    }

    private void forget(String key, Instant expiry) {
        if (!swept) {
            cooldowns.remove(key, expiry);
        }
    }

    /**
     * Returns the keys whose cooldown has run out since the last call, and forgets them. Call it
     * on a timer to act at the moment a cooldown ends. A key that was {@link #reset} or
     * {@link #clear}ed, or {@link #set} again before the sweep, is not returned.
     */
    public Set<String> sweepExpired() {
        swept = true;
        Instant now = clock.instant();
        Set<String> expired = new HashSet<>();
        for (Map.Entry<String, Instant> entry : cooldowns.entrySet()) {
            if (now.isAfter(entry.getValue()) && cooldowns.remove(entry.getKey(), entry.getValue())) {
                expired.add(entry.getKey());
            }
        }
        return expired;
    }

    public void set(String key) {
        cooldowns.put(key, clock.instant().plus(duration));
    }

    public void reset(String key) {
        cooldowns.remove(key);
    }

    public void clear() {
        cooldowns.clear();
    }
}
