package tech.aurasoftware.peeklib.gui;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class GuiManager {

    private final JavaPlugin plugin;
    private final Map<String, Gui> guis = new HashMap<>();

    public GuiManager(JavaPlugin plugin) {
        this.plugin = plugin;
        GuiListener.register(plugin);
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

    public Gui loadFromConfig(String name, ConfigurationSection section) {
        Gui gui = loadTemplate(section).create();
        registerGui(name, gui);
        return gui;
    }

    /**
     * Reads a GUI that code draws for each viewer, see {@link GuiTemplate#create(java.util.function.Consumer)}.
     *
     * @throws IllegalArgumentException when an item names a material that does not exist
     */
    public GuiTemplate loadTemplate(ConfigurationSection section) {
        return GuiTemplate.fromConfig(section, this);
    }

    JavaPlugin getPlugin() {
        return plugin;
    }

    public Map<String, Gui> getGuis() {
        return Collections.unmodifiableMap(guis);
    }
}
