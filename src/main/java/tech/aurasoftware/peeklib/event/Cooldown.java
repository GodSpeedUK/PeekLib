package tech.aurasoftware.peeklib.event;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class Cooldown {

    private final Duration duration;
    private final Map<String, Instant> cooldowns = new ConcurrentHashMap<>();

    private Cooldown(Duration duration) {
        this.duration = duration;
    }

    public static Cooldown of(Duration duration) {
        return new Cooldown(duration);
    }

    public static Cooldown ofSeconds(long seconds) {
        return new Cooldown(Duration.ofSeconds(seconds));
    }

    public static Cooldown ofMillis(long millis) {
        return new Cooldown(Duration.ofMillis(millis));
    }

    public boolean isOnCooldown(String key) {
        Instant expiry = cooldowns.get(key);
        if (expiry == null) return false;
        if (Instant.now().isAfter(expiry)) {
            cooldowns.remove(key);
            return false;
        }
        return true;
    }

    public Duration getRemaining(String key) {
        Instant expiry = cooldowns.get(key);
        if (expiry == null) return Duration.ZERO;
        Duration remaining = Duration.between(Instant.now(), expiry);
        if (remaining.isNegative()) {
            cooldowns.remove(key);
            return Duration.ZERO;
        }
        return remaining;
    }

    public void set(String key) {
        cooldowns.put(key, Instant.now().plus(duration));
    }

    public void reset(String key) {
        cooldowns.remove(key);
    }

    public void clear() {
        cooldowns.clear();
    }
}
