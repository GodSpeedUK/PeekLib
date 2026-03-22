package tech.aurasoftware.peeklib.gui.action;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

public class CloseAction implements GuiAction {

    @Override
    public void execute(Player player, InventoryClickEvent event) {
        player.closeInventory();
    }
}
