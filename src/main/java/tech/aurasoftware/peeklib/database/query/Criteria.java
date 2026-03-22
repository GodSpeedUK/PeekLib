package tech.aurasoftware.peeklib.database.query;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

public class Criteria {

    private final List<CriteriaEntry> entries = new ArrayList<>();
    private final List<LogicalGroup> groups = new ArrayList<>();

    private Criteria() {
    }

    // --- Static factory methods ---

    public static Criteria eq(String field, Object value) {
        Criteria c = new Criteria();
        c.entries.add(new CriteriaEntry(field, Operator.EQ, value));
        return c;
    }

    public static Criteria ne(String field, Object value) {
        Criteria c = new Criteria();
        c.entries.add(new CriteriaEntry(field, Operator.NE, value));
        return c;
    }

    public static Criteria gt(String field, Object value) {
        Criteria c = new Criteria();
        c.entries.add(new CriteriaEntry(field, Operator.GT, value));
        return c;
    }

    public static Criteria gte(String field, Object value) {
        Criteria c = new Criteria();
        c.entries.add(new CriteriaEntry(field, Operator.GTE, value));
        return c;
    }

    public static Criteria lt(String field, Object value) {
        Criteria c = new Criteria();
        c.entries.add(new CriteriaEntry(field, Operator.LT, value));
        return c;
    }

    public static Criteria lte(String field, Object value) {
        Criteria c = new Criteria();
        c.entries.add(new CriteriaEntry(field, Operator.LTE, value));
        return c;
    }

    public static Criteria like(String field, String pattern) {
        Criteria c = new Criteria();
        c.entries.add(new CriteriaEntry(field, Operator.LIKE, pattern));
        return c;
    }

    public static Criteria in(String field, Collection<?> values) {
        Criteria c = new Criteria();
        c.entries.add(new CriteriaEntry(field, Operator.IN, new ArrayList<>(values)));
        return c;
    }

    public static Criteria in(String field, Object... values) {
        return in(field, Arrays.asList(values));
    }

    public static Criteria isNull(String field) {
        Criteria c = new Criteria();
        c.entries.add(new CriteriaEntry(field, Operator.IS_NULL, null));
        return c;
    }

    public static Criteria isNotNull(String field) {
        Criteria c = new Criteria();
        c.entries.add(new CriteriaEntry(field, Operator.IS_NOT_NULL, null));
        return c;
    }

    // --- Combination methods ---

    public Criteria and(Criteria other) {
        groups.add(new LogicalGroup(LogicalOperator.AND, other));
        return this;
    }

    public Criteria or(Criteria other) {
        groups.add(new LogicalGroup(LogicalOperator.OR, other));
        return this;
    }

    // --- Accessors ---

    public List<CriteriaEntry> getEntries() {
        return entries;
    }

    public List<LogicalGroup> getGroups() {
        return groups;
    }

    // --- Inner types ---

    public enum Operator {
        EQ, NE, GT, GTE, LT, LTE, LIKE, IN, IS_NULL, IS_NOT_NULL
    }

    public enum LogicalOperator {
        AND, OR
    }

    public record CriteriaEntry(String field, Operator operator, Object value) {
    }

    public record LogicalGroup(LogicalOperator operator, Criteria criteria) {
    }
}
