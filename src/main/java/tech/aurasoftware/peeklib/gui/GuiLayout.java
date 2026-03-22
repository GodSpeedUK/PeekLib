package tech.aurasoftware.peeklib.gui;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GuiLayout {

    private GuiLayout() {
    }

    public static Map<Integer, Character> parse(List<String> layout) {
        Map<Integer, Character> slotMap = new HashMap<>();
        int slot = 0;
        for (String row : layout) {
            for (int i = 0; i < row.length() && i < 9; i++) {
                char c = row.charAt(i);
                if (c != ' ') {
                    slotMap.put(slot, c);
                }
                slot++;
            }
        }
        return slotMap;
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
