package tech.aurasoftware.peeklib.player;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class PlayerDataManager<T extends PlayerData> implements Listener {

    private final JavaPlugin plugin;
    private final PlayerDataProvider<T> provider;
    private final Map<UUID, T> cache = new ConcurrentHashMap<>();

    public PlayerDataManager(JavaPlugin plugin, PlayerDataProvider<T> provider) {
        this.plugin = plugin;
        this.provider = provider;
        plugin.getServer().getPluginManager().registerEvents(this, plugin);

        // Load data for already online players (in case of reload)
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            loadPlayer(player.getUniqueId());
        }
    }

    public CompletableFuture<T> loadPlayer(UUID uuid) {
        return provider.load(uuid).thenApply(data -> {
            if (data == null) {
                data = provider.create(uuid);
            }
            cache.put(uuid, data);
            return data;
        }).exceptionally(e -> {
            plugin.getLogger().log(Level.SEVERE, "Failed to load player data for " + uuid, e);
            T fallback = provider.create(uuid);
            cache.put(uuid, fallback);
            return fallback;
        });
    }

    public T get(UUID uuid) {
        return cache.get(uuid);
    }

    public T get(Player player) {
        return cache.get(player.getUniqueId());
    }

    public Collection<T> getAll() {
        return cache.values();
    }

    public CompletableFuture<Void> savePlayer(UUID uuid) {
        T data = cache.get(uuid);
        if (data == null) {
            return CompletableFuture.completedFuture(null);
        }
        return provider.save(data).exceptionally(e -> {
            plugin.getLogger().log(Level.SEVERE, "Failed to save player data for " + uuid, e);
            return null;
        });
    }

    public CompletableFuture<Void> saveAll() {
        CompletableFuture<?>[] futures = cache.entrySet().stream()
                .map(entry -> provider.save(entry.getValue()).exceptionally(e -> {
                    plugin.getLogger().log(Level.SEVERE, "Failed to save player data for " + entry.getKey(), e);
                    return null;
                }))
                .toArray(CompletableFuture[]::new);
        return CompletableFuture.allOf(futures);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        loadPlayer(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        savePlayer(uuid).thenRun(() -> cache.remove(uuid));
    }

    public void shutdown() {
        saveAll().join();
        cache.clear();
    }
}
