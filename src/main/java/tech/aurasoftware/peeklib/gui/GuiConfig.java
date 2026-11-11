package tech.aurasoftware.peeklib.gui;

import de.exlll.configlib.Configuration;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A GUI file as a config class, for plugins that keep their defaults in code and let
 * {@link tech.aurasoftware.peeklib.config.ConfigManager} write the file. The file it produces is
 * the one {@link GuiManager#loadFromConfig} reads. Extend it to keep a menu's own settings in
 * the same file.
 */
@Configuration
public class GuiConfig {

    public String title = "&8GUI";
    public int rows = 3;
    public Map<String, GuiItemConfig> items = new LinkedHashMap<>();
    public List<String> layout = new ArrayList<>();

    public GuiConfig() {
    }

    public GuiConfig(String title, int rows) {
        this.title = title;
        this.rows = rows;
    }

    public GuiConfig item(String key, GuiItemConfig item) {
        items.put(key, item);
        return this;
    }

    public GuiConfig layout(String... rows) {
        layout = new ArrayList<>(List.of(rows));
        return this;
    }

    /** As {@link #toTemplate(GuiManager)}, without support for {@code open} actions. */
    public GuiTemplate toTemplate() {
        return toTemplate(null);
    }

    /**
     * @throws IllegalArgumentException when an item names a material that does not exist
     */
    public GuiTemplate toTemplate(GuiManager manager) {
        GuiTemplate.Builder builder = GuiTemplate.builder().title(title).rows(rows).layout(layout);
        items.forEach((key, item) -> {
            if (item != null) {
                builder.item(key, item.toTemplate(), GuiTemplate.parseActions(item.actionMaps(), manager));
            }
        });
        return builder.build();
    }
}
