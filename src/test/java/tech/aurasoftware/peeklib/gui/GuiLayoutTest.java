package tech.aurasoftware.peeklib.gui;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GuiLayoutTest {

    @Test
    void aShortRowDoesNotShiftTheRowsBelow() {
        Map<Integer, Character> slots = GuiLayout.parse(List.of("ab", " c"));
        assertEquals(Map.of(0, 'a', 1, 'b', 10, 'c'), slots);
    }

    @Test
    void charactersPastTheNinthAreIgnored() {
        assertEquals(Map.of(8, 'x'), GuiLayout.parse(List.of("        xy")));
    }

    @Test
    void slotsAreInReadingOrder() {
        List<String> layout = List.of("    i    ", " fffffff ", "b  p n   ");
        assertEquals(List.of(10, 11, 12, 13, 14, 15, 16), GuiLayout.slots(layout, 'f'));
        assertEquals(List.of(18), GuiLayout.slots(layout, 'b'));
        assertEquals(List.of(), GuiLayout.slots(layout, 'z'));
        assertEquals(List.of(), GuiLayout.slots(layout, ' '));
    }
}
