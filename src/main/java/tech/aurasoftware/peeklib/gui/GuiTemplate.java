package tech.aurasoftware.peeklib.gui;

import org.bukkit.configuration.ConfigurationSection;
import tech.aurasoftware.peeklib.gui.action.CloseAction;
import tech.aurasoftware.peeklib.gui.action.CommandAction;
import tech.aurasoftware.peeklib.gui.action.GuiAction;
import tech.aurasoftware.peeklib.gui.action.MessageAction;
import tech.aurasoftware.peeklib.gui.action.OpenGuiAction;
import tech.aurasoftware.peeklib.gui.action.SoundAction;
import tech.aurasoftware.peeklib.item.ItemTemplate;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.logging.Logger;

/**
 * A GUI as it is written in config: {@code title}, {@code rows}, {@code items} and
 * {@code layout}. Each character of the layout names the item shown in that slot.
 *
 * <p>{@link #create()} gives the fixed GUI the config describes. {@link #create(Consumer)} gives
 * a {@link TemplateGui}, drawn for one viewer: the config still decides where things are and
 * what they look like, the code fills in placeholders, lists and clicks.
 *
 * <p>An item whose key is longer than one character is not placed by the layout. It is a named
 * look that code can show in place of another item, see {@link GuiIcon#item(String)}.
 */
public final class GuiTemplate {

    private final String title;
    private final int rows;
    private final List<String> layout;
    private final Map<String, ItemTemplate> items;
    private final Map<String, List<GuiAction>> actions;

    private GuiTemplate(Builder builder) {
        this.title = builder.title;
        this.rows = Math.max(1, Math.min(6, builder.rows));
        this.layout = List.copyOf(builder.layout);
        this.items = new LinkedHashMap<>(builder.items);
        this.actions = new LinkedHashMap<>();
        builder.actions.forEach((key, list) -> actions.put(key, List.copyOf(list)));
    }

    public static Builder builder() {
        return new Builder();
    }

    /** Reads a template whose {@code open} actions cannot be used, as they need a {@link GuiManager}. */
    public static GuiTemplate fromConfig(ConfigurationSection section) {
        return fromConfig(section, null);
    }

    /**
     * @throws IllegalArgumentException when an item names a material that does not exist
     */
    public static GuiTemplate fromConfig(ConfigurationSection section, GuiManager manager) {
        Builder builder = builder()
                .title(section.getString("title", "&8GUI"))
                .rows(section.getInt("rows", 3))
                .layout(section.getStringList("layout"));

        ConfigurationSection itemsSection = section.getConfigurationSection("items");
        if (itemsSection != null) {
            for (String key : itemsSection.getKeys(false)) {
                ConfigurationSection itemSection = itemsSection.getConfigurationSection(key);
                if (itemSection == null) continue;
                builder.item(key, ItemTemplate.fromConfig(itemSection),
                        parseActions(itemSection.getMapList("actions"), manager));
            }
        }
        return builder.build();
    }

    static List<GuiAction> parseActions(List<? extends Map<?, ?>> actionMaps, GuiManager manager) {
        List<GuiAction> actions = new ArrayList<>();
        if (actionMaps != null) {
            for (Map<?, ?> actionMap : actionMaps) {
                GuiAction action = parseAction(actionMap, manager);
                if (action != null) {
                    actions.add(action);
                }
            }
        }
        return actions;
    }

    private static GuiAction parseAction(Map<?, ?> actionMap, GuiManager manager) {
        Logger logger = manager != null ? manager.getPlugin().getLogger() : Logger.getLogger("PeekLib");
        String type = String.valueOf(actionMap.get("type")).toLowerCase(Locale.ROOT);
        String value = actionMap.containsKey("value") ? String.valueOf(actionMap.get("value")) : "";

        return switch (type) {
            case "command" -> new CommandAction(value);
            case "close" -> new CloseAction();
            case "message" -> new MessageAction(value);
            case "open" -> {
                if (manager == null) {
                    logger.warning("GUI action 'open' needs a GuiManager: " + value);
                    yield null;
                }
                yield new OpenGuiAction(value, manager);
            }
            case "sound" -> {
                String key = SoundAction.keyOf(value);
                if (key == null) {
                    logger.warning("Invalid sound in GUI action: " + value);
                    yield null;
                }
                yield new SoundAction(key, number(actionMap.get("volume")), number(actionMap.get("pitch")));
            }
            default -> {
                logger.warning("Unknown GUI action type: " + type);
                yield null;
            }
        };
    }

    private static float number(Object value) {
        if (value instanceof Number number) {
            return number.floatValue();
        }
        try {
            return value == null ? 1.0f : Float.parseFloat(String.valueOf(value));
        } catch (NumberFormatException e) {
            return 1.0f;
        }
    }

    /** The GUI exactly as configured, the same for every viewer. */
    public Gui create() {
        Gui gui = new Gui(title, rows);
        for (char key : getKeys()) {
            ItemTemplate item = getItem(key);
            if (item == null) continue;
            GuiItem guiItem = new GuiItem(item.build(), getActions(String.valueOf(key)));
            for (int slot : getSlots(key)) {
                gui.setItem(slot, guiItem);
            }
        }
        return gui;
    }

    /**
     * A GUI drawn for one viewer.
     *
     * @param renderer fills in what the config cannot know. It runs each time the GUI is opened
     *                 or refreshed; what it set the time before is forgotten first.
     */
    public TemplateGui create(Consumer<TemplateGui> renderer) {
        return new TemplateGui(this, renderer);
    }

    public String getTitle() {
        return title;
    }

    public int getRows() {
        return rows;
    }

    public List<String> getLayout() {
        return layout;
    }

    /** The characters used in the layout, in the order they first appear. */
    public Set<Character> getKeys() {
        Set<Character> keys = new LinkedHashSet<>();
        for (String row : layout) {
            for (int i = 0; i < row.length() && i < 9; i++) {
                if (row.charAt(i) != ' ') {
                    keys.add(row.charAt(i));
                }
            }
        }
        return keys;
    }

    /** The slots a layout character occupies inside this GUI's rows, from the top left. */
    public List<Integer> getSlots(char key) {
        List<Integer> slots = GuiLayout.slots(layout, key);
        slots.removeIf(slot -> slot >= rows * 9);
        return slots;
    }

    public ItemTemplate getItem(char key) {
        return items.get(String.valueOf(key));
    }

    public ItemTemplate getItem(String key) {
        return items.get(key);
    }

    /** The actions configured for an item; empty when it has none. */
    public List<GuiAction> getActions(String key) {
        return actions.getOrDefault(key, List.of());
    }

    public static final class Builder {

        private String title = "&8GUI";
        private int rows = 3;
        private final List<String> layout = new ArrayList<>();
        private final Map<String, ItemTemplate> items = new LinkedHashMap<>();
        private final Map<String, List<GuiAction>> actions = new LinkedHashMap<>();

        private Builder() {
        }

        public Builder title(String title) {
            this.title = title;
            return this;
        }

        public Builder rows(int rows) {
            this.rows = rows;
            return this;
        }

        public Builder layout(List<String> rows) {
            layout.clear();
            layout.addAll(rows);
            return this;
        }

        public Builder layout(String... rows) {
            return layout(List.of(rows));
        }

        public Builder item(String key, ItemTemplate item) {
            return item(key, item, List.of());
        }

        public Builder item(String key, ItemTemplate item, List<GuiAction> itemActions) {
            items.put(key, item);
            actions.put(key, new ArrayList<>(itemActions));
            return this;
        }

        /**
         * @throws IllegalArgumentException when an item names a material that does not exist
         */
        public GuiTemplate build() {
            items.forEach((key, item) -> {
                try {
                    item.resolveMaterial();
                } catch (IllegalArgumentException e) {
                    throw new IllegalArgumentException("GUI '" + title + "', item '" + key + "': " + e.getMessage());
                }
            });
            return new GuiTemplate(this);
        }
    }
}
