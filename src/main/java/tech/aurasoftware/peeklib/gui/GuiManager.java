package tech.aurasoftware.peeklib.gui;

import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import tech.aurasoftware.peeklib.config.serializer.ItemStackSerializer;
import tech.aurasoftware.peeklib.gui.action.*;
import tech.aurasoftware.peeklib.utils.Utils;

import java.util.*;

public class GuiManager {

    private final JavaPlugin plugin;
    private final Map<String, Gui> guis = new HashMap<>();

    public GuiManager(JavaPlugin plugin) {
        this.plugin = plugin;
        plugin.getServer().getPluginManager().registerEvents(new GuiListener(), plugin);
    }

    public void registerGui(String name, Gui gui) {
        guis.put(name.toLowerCase(), gui);
    }

    public Gui getGui(String name) {
        return guis.get(name.toLowerCase());
    }

    public void unregisterGui(String name) {
        guis.remove(name.toLowerCase());
    }

    @SuppressWarnings("unchecked")
    public Gui loadFromConfig(String name, ConfigurationSection section) {
        String title = section.getString("title", "&8GUI");
        int rows = section.getInt("rows", 3);

        Gui gui = new Gui(title, rows);

        // Parse items
        Map<Character, GuiItem> itemMap = new HashMap<>();
        ConfigurationSection itemsSection = section.getConfigurationSection("items");
        if (itemsSection != null) {
            for (String key : itemsSection.getKeys(false)) {
                if (key.length() != 1) continue;
                char keyChar = key.charAt(0);

                ConfigurationSection itemSection = itemsSection.getConfigurationSection(key);
                if (itemSection == null) continue;

                ItemStack itemStack = parseItemStack(itemSection);
                GuiItem guiItem = new GuiItem(itemStack);

                // Parse actions
                if (itemSection.contains("actions")) {
                    List<Map<?, ?>> actions = itemSection.getMapList("actions");
                    for (Map<?, ?> actionMap : actions) {
                        GuiAction action = parseAction(actionMap);
                        if (action != null) {
                            guiItem.addAction(action);
                        }
                    }
                }

                itemMap.put(keyChar, guiItem);
            }
        }

        // Parse layout
        List<String> layout = section.getStringList("layout");
        if (!layout.isEmpty()) {
            GuiLayout.apply(gui, layout, itemMap);
        }

        registerGui(name, gui);
        return gui;
    }

    private ItemStack parseItemStack(ConfigurationSection section) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("material", section.getString("material", "STONE"));
        if (section.contains("amount")) map.put("amount", section.getInt("amount"));
        if (section.contains("name")) map.put("name", section.getString("name"));
        if (section.contains("lore")) map.put("lore", section.getStringList("lore"));
        if (section.contains("customModelData")) map.put("customModelData", section.getInt("customModelData"));
        if (section.contains("enchantments")) {
            ConfigurationSection enchSection = section.getConfigurationSection("enchantments");
            if (enchSection != null) {
                Map<String, Object> enchants = new LinkedHashMap<>();
                for (String key : enchSection.getKeys(false)) {
                    enchants.put(key, enchSection.getInt(key));
                }
                map.put("enchantments", enchants);
            }
        }
        if (section.contains("flags")) map.put("flags", section.getStringList("flags"));
        if (section.contains("unbreakable")) map.put("unbreakable", section.getBoolean("unbreakable"));

        return ItemStackSerializer.deserialize(map);
    }

    private GuiAction parseAction(Map<?, ?> actionMap) {
        String type = String.valueOf(actionMap.get("type")).toLowerCase();
        String value = actionMap.containsKey("value") ? String.valueOf(actionMap.get("value")) : "";

        return switch (type) {
            case "command" -> new CommandAction(value);
            case "close" -> new CloseAction();
            case "open" -> new OpenGuiAction(value, this);
            case "message" -> new MessageAction(value);
            case "sound" -> {
                try {
                    Sound sound = Sound.valueOf(value.toUpperCase());
                    float volume = actionMap.containsKey("volume") ? ((Number) actionMap.get("volume")).floatValue() : 1.0f;
                    float pitch = actionMap.containsKey("pitch") ? ((Number) actionMap.get("pitch")).floatValue() : 1.0f;
                    yield new SoundAction(sound, volume, pitch);
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("Invalid sound in GUI action: " + value);
                    yield null;
                }
            }
            default -> {
                plugin.getLogger().warning("Unknown GUI action type: " + type);
                yield null;
            }
        };
    }

    public Map<String, Gui> getGuis() {
        return Collections.unmodifiableMap(guis);
    }
}
