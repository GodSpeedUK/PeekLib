package tech.aurasoftware.peeklib.scoreboard;

import java.util.ArrayList;
import java.util.List;

/** Works out which rows of a sidebar need rewriting when its lines change. */
final class LineDiff {

    private LineDiff() {
    }

    /** The rows whose text has to be written: new rows, and rows whose text differs. */
    static List<Integer> changedRows(List<String> old, List<String> updated) {
        List<Integer> rows = new ArrayList<>();
        for (int i = 0; i < updated.size(); i++) {
            if (i >= old.size() || !old.get(i).equals(updated.get(i))) {
                rows.add(i);
            }
        }
        return rows;
    }

    /** Scores count down from the top row, so a changed row count changes every score. */
    static boolean needsRescore(List<String> old, List<String> updated) {
        return old.size() != updated.size();
    }
}
