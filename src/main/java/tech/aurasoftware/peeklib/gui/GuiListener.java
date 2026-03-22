package tech.aurasoftware.peeklib.gui;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

public class GuiListener implements Listener {

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getClickedInventory() == null) return;

        if (event.getInventory().getHolder() instanceof Gui gui) {
            event.setCancelled(true);

            // Only process clicks in the top inventory (the GUI itself)
            if (event.getClickedInventory().getHolder() != gui) return;

            GuiItem guiItem = gui.getItem(event.getSlot());
            if (guiItem != null) {
                guiItem.getActions().forEach(action -> action.execute(player, event));
            }
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof Gui) {
            event.setCancelled(true);
        }
    }
}
