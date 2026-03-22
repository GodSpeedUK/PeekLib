package tech.aurasoftware.peeklib.config;

import de.exlll.configlib.YamlConfigurationProperties;
import de.exlll.configlib.YamlConfigurations;
import org.bukkit.plugin.java.JavaPlugin;

import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ConfigManager {

    private final JavaPlugin plugin;
    private final Map<Class<?>, Object> configCache = new ConcurrentHashMap<>();
    private final Map<Class<?>, Path> configPaths = new ConcurrentHashMap<>();

    public ConfigManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public static ConfigManager of(JavaPlugin plugin) {
        return new ConfigManager(plugin);
    }

    @SuppressWarnings("unchecked")
    public <T> T load(Class<T> configClass, String fileName) {
        Path path = plugin.getDataFolder().toPath().resolve(fileName);
        return load(configClass, path);
    }

    @SuppressWarnings("unchecked")
    public <T> T load(Class<T> configClass, Path path) {
        YamlConfigurationProperties properties = YamlConfigurationProperties.newBuilder()
                .createParentDirectories(true)
                .build();

        T config = YamlConfigurations.update(path, configClass, properties);
        configCache.put(configClass, config);
        configPaths.put(configClass, path);
        return config;
    }

    @SuppressWarnings("unchecked")
    public <T> void save(T config) {
        Class<?> configClass = config.getClass();
        Path path = configPaths.get(configClass);
        if (path == null) {
            throw new IllegalStateException("Config " + configClass.getName() + " was not loaded via ConfigManager — no path found.");
        }

        YamlConfigurations.save(path, (Class<T>) configClass, config);
    }

    @SuppressWarnings("unchecked")
    public <T> T reload(Class<T> configClass) {
        Path path = configPaths.get(configClass);
        if (path == null) {
            throw new IllegalStateException("Config " + configClass.getName() + " was not loaded via ConfigManager — cannot reload.");
        }
        return load(configClass, path);
    }

    @SuppressWarnings("unchecked")
    public <T> T get(Class<T> configClass) {
        return (T) configCache.get(configClass);
    }

    public Path getDataFolder() {
        return plugin.getDataFolder().toPath();
    }
}
