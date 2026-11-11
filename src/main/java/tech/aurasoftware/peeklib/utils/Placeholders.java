package tech.aurasoftware.peeklib.utils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Values for {@code %key%} placeholders. Values are inserted as they are: a value that should
 * carry colour has to be colourised by the caller.
 */
public final class Placeholders {

    private final Map<String, String> values = new LinkedHashMap<>();

    public static Placeholders empty() {
        return new Placeholders();
    }

    /**
     * @param pairs key, value, key, value, ...
     */
    public static Placeholders of(Object... pairs) {
        if (pairs.length % 2 != 0) {
            throw new IllegalArgumentException("Placeholders need a value for every key");
        }
        Placeholders placeholders = new Placeholders();
        for (int i = 0; i < pairs.length; i += 2) {
            placeholders.with(String.valueOf(pairs[i]), pairs[i + 1]);
        }
        return placeholders;
    }

    public Placeholders with(String key, Object value) {
        values.put(key, String.valueOf(value));
        return this;
    }

    public Placeholders withAll(Placeholders other) {
        values.putAll(other.values);
        return this;
    }

    public Placeholders clear() {
        values.clear();
        return this;
    }

    public boolean isEmpty() {
        return values.isEmpty();
    }

    /** Replaces every known {@code %key%}. Unknown ones, and lone percent signs, stay. */
    public String apply(String text) {
        if (text == null || values.isEmpty() || text.indexOf('%') < 0) {
            return text;
        }
        StringBuilder result = new StringBuilder(text.length() + 16);
        int position = 0;
        while (position < text.length()) {
            int open = text.indexOf('%', position);
            int close = open < 0 ? -1 : text.indexOf('%', open + 1);
            if (close < 0) {
                break;
            }
            String value = values.get(text.substring(open + 1, close));
            if (value == null) {
                // Not a placeholder: the closing sign may open the next one
                result.append(text, position, close);
                position = close;
            } else {
                result.append(text, position, open).append(value);
                position = close + 1;
            }
        }
        return result.append(text, position, text.length()).toString();
    }

    public List<String> apply(List<String> lines) {
        List<String> result = new ArrayList<>(lines.size());
        for (String line : lines) {
            result.add(apply(line));
        }
        return result;
    }
}
