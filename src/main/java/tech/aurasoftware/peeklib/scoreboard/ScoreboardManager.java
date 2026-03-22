package tech.aurasoftware.peeklib.scoreboard;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ScoreboardManager implements Listener {

    private final Map<UUID, PeekScoreboard> scoreboards = new ConcurrentHashMap<>();

    public ScoreboardManager(JavaPlugin plugin) {
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    public PeekScoreboard create(Player player, String title) {
        PeekScoreboard existing = scoreboards.get(player.getUniqueId());
        if (existing != null) {
            existing.destroy();
        }

        PeekScoreboard scoreboard = new PeekScoreboard(player, title);
        scoreboards.put(player.getUniqueId(), scoreboard);
        scoreboard.show();
        return scoreboard;
    }

    public PeekScoreboard get(Player player) {
        return scoreboards.get(player.getUniqueId());
    }

    public void remove(Player player) {
        PeekScoreboard scoreboard = scoreboards.remove(player.getUniqueId());
        if (scoreboard != null) {
            scoreboard.destroy();
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        remove(event.getPlayer());
    }

    public void removeAll() {
        scoreboards.values().forEach(PeekScoreboard::destroy);
        scoreboards.clear();
    }
}
