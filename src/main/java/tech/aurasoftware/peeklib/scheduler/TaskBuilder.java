package tech.aurasoftware.peeklib.scheduler;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

public class TaskBuilder {

    private final JavaPlugin plugin;
    private boolean async = false;
    private long delay = 0;
    private long period = -1;

    private TaskBuilder(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public static TaskBuilder of(JavaPlugin plugin) {
        return new TaskBuilder(plugin);
    }

    public TaskBuilder async() {
        this.async = true;
        return this;
    }

    public TaskBuilder sync() {
        this.async = false;
        return this;
    }

    public TaskBuilder delay(long ticks) {
        this.delay = ticks;
        return this;
    }

    public TaskBuilder repeat(long ticks) {
        this.period = ticks;
        return this;
    }

    public BukkitTask run(Runnable task) {
        if (period > 0) {
            if (async) {
                return Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, task, delay, period);
            }
            return Bukkit.getScheduler().runTaskTimer(plugin, task, delay, period);
        }

        if (delay > 0) {
            if (async) {
                return Bukkit.getScheduler().runTaskLaterAsynchronously(plugin, task, delay);
            }
            return Bukkit.getScheduler().runTaskLater(plugin, task, delay);
        }

        if (async) {
            return Bukkit.getScheduler().runTaskAsynchronously(plugin, task);
        }
        return Bukkit.getScheduler().runTask(plugin, task);
    }
}
