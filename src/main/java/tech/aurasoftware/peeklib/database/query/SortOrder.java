package tech.aurasoftware.peeklib.database.query;

import java.util.ArrayList;
import java.util.List;

public class SortOrder {

    private final List<SortEntry> entries = new ArrayList<>();

    private SortOrder() {
    }

    public static SortOrder asc(String field) {
        SortOrder order = new SortOrder();
        order.entries.add(new SortEntry(field, Direction.ASC));
        return order;
    }

    public static SortOrder desc(String field) {
        SortOrder order = new SortOrder();
        order.entries.add(new SortEntry(field, Direction.DESC));
        return order;
    }

    public SortOrder thenAsc(String field) {
        entries.add(new SortEntry(field, Direction.ASC));
        return this;
    }

    public SortOrder thenDesc(String field) {
        entries.add(new SortEntry(field, Direction.DESC));
        return this;
    }

    public List<SortEntry> getEntries() {
        return entries;
    }

    public enum Direction {
        ASC, DESC
    }

    public record SortEntry(String field, Direction direction) {
    }
}
