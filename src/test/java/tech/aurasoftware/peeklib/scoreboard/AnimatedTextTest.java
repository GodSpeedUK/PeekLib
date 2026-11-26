package tech.aurasoftware.peeklib.scoreboard;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnimatedTextTest {

    @Test
    void fixedTextIgnoresTheTick() {
        AnimatedText text = AnimatedText.fixed("hi");
        assertFalse(text.isAnimated());
        assertEquals("hi", text.at(0));
        assertEquals("hi", text.at(999));
    }

    @Test
    void framesCycleEveryInterval() {
        AnimatedText text = AnimatedText.of(5, "a", "b", "c");
        assertTrue(text.isAnimated());
        assertEquals("a", text.at(0));
        assertEquals("a", text.at(4));
        assertEquals("b", text.at(5));
        assertEquals("c", text.at(10));
        assertEquals("a", text.at(15));
    }

    @Test
    void badIntervalAndNegativeTickAreSafe() {
        AnimatedText text = AnimatedText.of(0, "a", "b");
        assertEquals("b", text.at(1));
        assertEquals("a", text.at(-5));
    }
}
