package tech.aurasoftware.peeklib.config;

import de.exlll.configlib.YamlConfigurationProperties;
import de.exlll.configlib.YamlConfigurations;
import org.bukkit.plugin.java.JavaPlugin;

import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public class ConfigManager {

    private final JavaPlugin plugin;
    private final Map<Class<?>, Object> configCache = new ConcurrentHashMap<>();
    private final Map<Class<?>, Path> configPaths = new ConcurrentHashMap<>();
    private final Map<Class<?>, YamlConfigurationProperties> configProperties = new ConcurrentHashMap<>();

    public ConfigManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public static ConfigManager of(JavaPlugin plugin) {
        return new ConfigManager(plugin);
    }

    public <T> T load(Class<T> configClass, String fileName) {
        return load(configClass, fileName, null);
    }

    /**
     * @param tweak changes how the file is read and written, for example
     *              {@code b -> b.setNameFormatter(NameFormatters.LOWER_KEBAB_CASE)} for kebab-case
     *              keys. {@link #save} and {@link #reload} keep using it.
     */
    public <T> T load(Class<T> configClass, String fileName, Consumer<YamlConfigurationProperties.Builder<?>> tweak) {
        return load(configClass, plugin.getDataFolder().toPath().resolve(fileName), tweak);
    }

    public <T> T load(Class<T> configClass, Path path) {
        return load(configClass, path, null);
    }

    public <T> T load(Class<T> configClass, Path path, Consumer<YamlConfigurationProperties.Builder<?>> tweak) {
        YamlConfigurationProperties.Builder<?> builder = YamlConfigurationProperties.newBuilder()
                .createParentDirectories(true);
        if (tweak != null) {
            tweak.accept(builder);
        }
        return loadWith(configClass, path, builder.build());
    }

    private <T> T loadWith(Class<T> configClass, Path path, YamlConfigurationProperties properties) {
        T config = YamlConfigurations.update(path, configClass, properties);
        configCache.put(configClass, config);
        configPaths.put(configClass, path);
        configProperties.put(configClass, properties);
        return config;
    }

    @SuppressWarnings("unchecked")
    public <T> void save(T config) {
        Class<?> configClass = config.getClass();
        Path path = configPaths.get(configClass);
        if (path == null) {
            throw new IllegalStateException("Config " + configClass.getName() + " was not loaded via ConfigManager — no path found.");
        }

        YamlConfigurations.save(path, (Class<T>) configClass, config, configProperties.get(configClass));
    }

    public <T> T reload(Class<T> configClass) {
        Path path = configPaths.get(configClass);
        if (path == null) {
            throw new IllegalStateException("Config " + configClass.getName() + " was not loaded via ConfigManager — cannot reload.");
        }
        return loadWith(configClass, path, configProperties.get(configClass));
    }

    @SuppressWarnings("unchecked")
    public <T> T get(Class<T> configClass) {
        return (T) configCache.get(configClass);
    }

    public Path getDataFolder() {
        return plugin.getDataFolder().toPath();
    }
}
