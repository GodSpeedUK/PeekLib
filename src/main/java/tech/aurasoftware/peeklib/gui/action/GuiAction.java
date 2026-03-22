package tech.aurasoftware.peeklib.gui.action;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

@FunctionalInterface
public interface GuiAction {

    void execute(Player player, InventoryClickEvent event);
}
