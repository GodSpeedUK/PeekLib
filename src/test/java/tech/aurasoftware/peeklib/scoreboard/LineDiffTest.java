package tech.aurasoftware.peeklib.scoreboard;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LineDiffTest {

    @Test
    void identicalLinesChangeNothing() {
        List<String> lines = List.of("a", "b");
        assertEquals(List.of(), LineDiff.changedRows(lines, lines));
        assertFalse(LineDiff.needsRescore(lines, lines));
    }

    @Test
    void onlyChangedRowsAreRewritten() {
        assertEquals(List.of(1), LineDiff.changedRows(List.of("a", "b", "c"), List.of("a", "x", "c")));
    }

    @Test
    void newRowsAreWrittenAndRescored() {
        List<String> old = List.of("a");
        List<String> updated = List.of("a", "b", "c");
        assertEquals(List.of(1, 2), LineDiff.changedRows(old, updated));
        assertTrue(LineDiff.needsRescore(old, updated));
    }

    @Test
    void droppedRowsRescoreWithoutRewriting() {
        List<String> old = List.of("a", "b", "c");
        List<String> updated = List.of("a", "b");
        assertEquals(List.of(), LineDiff.changedRows(old, updated));
        assertTrue(LineDiff.needsRescore(old, updated));
    }
}
