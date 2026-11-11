package tech.aurasoftware.peeklib.gui;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.plugin.Plugin;
import tech.aurasoftware.peeklib.gui.action.GuiAction;

import java.util.List;
import java.util.logging.Level;

public class GuiListener implements Listener {

    private static Plugin owner;

    /**
     * Registers the one listener every {@link Gui} needs. Later calls do nothing while the plugin
     * it was registered with is still enabled, so any number of {@link GuiManager}s can exist.
     */
    static synchronized void register(Plugin plugin) {
        if (owner != null && owner.isEnabled()) {
            return;
        }
        plugin.getServer().getPluginManager().registerEvents(new GuiListener(), plugin);
        owner = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!(event.getInventory().getHolder() instanceof Gui gui)) return;

        event.setCancelled(true);

        // Only process clicks in the top inventory (the GUI itself)
        if (event.getClickedInventory() == null || event.getClickedInventory().getHolder() != gui) return;

        GuiItem guiItem = gui.getItem(event.getSlot());
        if (guiItem == null) return;

        // Copied: an action may redraw the GUI and replace this item
        for (GuiAction action : List.copyOf(guiItem.getActions())) {
            try {
                action.execute(player, event);
            } catch (RuntimeException e) {
                Plugin plugin = owner;
                if (plugin == null) throw e;
                plugin.getLogger().log(Level.SEVERE, "A GUI action failed for " + player.getName(), e);
            }
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof Gui) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder() instanceof Gui gui && event.getPlayer() instanceof Player player) {
            gui.handleClose(player, event.getInventory());
        }
    }
}
