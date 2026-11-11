package tech.aurasoftware.peeklib.utils;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PlaceholdersTest {

    @Test
    void replacesKnownKeys() {
        Placeholders placeholders = Placeholders.of("name", "Dan", "rank", 33);
        assertEquals("Dan is rank 33", placeholders.apply("%name% is rank %rank%"));
        assertEquals(List.of("Dan", "33"), placeholders.apply(List.of("%name%", "%rank%")));
    }

    @Test
    void leavesUnknownKeysAndLonePercentSigns() {
        Placeholders placeholders = Placeholders.of("max", 10);
        assertEquals("%other% 50% of 10 100%", placeholders.apply("%other% 50% of %max% 100%"));
    }

    @Test
    void insertsValuesAsTheyAre() {
        Placeholders placeholders = Placeholders.of("a", "%b%", "b", "x");
        assertEquals("%b% x", placeholders.apply("%a% %b%"));
    }

    @Test
    void laterValuesReplaceEarlierOnes() {
        Placeholders placeholders = Placeholders.of("page", 1).withAll(Placeholders.of("page", 2));
        assertEquals("2", placeholders.apply("%page%"));
    }

    @Test
    void needsAValueForEveryKey() {
        assertThrows(IllegalArgumentException.class, () -> Placeholders.of("key"));
    }
}
