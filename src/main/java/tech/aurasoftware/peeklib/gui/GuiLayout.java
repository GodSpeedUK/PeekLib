package tech.aurasoftware.peeklib.gui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GuiLayout {

    private GuiLayout() {
    }

    public static Map<Integer, Character> parse(List<String> layout) {
        Map<Integer, Character> slotMap = new HashMap<>();
        for (int row = 0; row < layout.size(); row++) {
            String line = layout.get(row);
            for (int i = 0; i < line.length() && i < 9; i++) {
                char c = line.charAt(i);
                if (c != ' ') {
                    slotMap.put(row * 9 + i, c);
                }
            }
        }
        return slotMap;
    }

    /** The slots a character occupies, from the top left. */
    public static List<Integer> slots(List<String> layout, char key) {
        List<Integer> slots = new ArrayList<>();
        if (key == ' ') {
            return slots;
        }
        for (int row = 0; row < layout.size(); row++) {
            String line = layout.get(row);
            for (int i = 0; i < line.length() && i < 9; i++) {
                if (line.charAt(i) == key) {
                    slots.add(row * 9 + i);
                }
            }
        }
        return slots;
    }

    public static Gui apply(Gui gui, List<String> layout, Map<Character, GuiItem> itemMap) {
        Map<Integer, Character> slotMap = parse(layout);
        for (Map.Entry<Integer, Character> entry : slotMap.entrySet()) {
            GuiItem item = itemMap.get(entry.getValue());
            if (item != null) {
                gui.setItem(entry.getKey(), item);
            }
        }
        return gui;
    }
}
