package tech.aurasoftware.peeklib.event;

import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.function.Consumer;

public class Events {

    private Events() {
    }

    public static <T extends Event> Listener listen(JavaPlugin plugin, Class<T> eventClass, Consumer<T> handler) {
        return listen(plugin, eventClass, EventPriority.NORMAL, handler);
    }

    @SuppressWarnings("unchecked")
    public static <T extends Event> Listener listen(JavaPlugin plugin, Class<T> eventClass, EventPriority priority, Consumer<T> handler) {
        Listener listener = new Listener() {};
        plugin.getServer().getPluginManager().registerEvent(
                eventClass,
                listener,
                priority,
                (l, event) -> {
                    if (eventClass.isInstance(event)) {
                        handler.accept((T) event);
                    }
                },
                plugin
        );
        return listener;
    }

    public static void unregister(Listener listener) {
        HandlerList.unregisterAll(listener);
    }
}
