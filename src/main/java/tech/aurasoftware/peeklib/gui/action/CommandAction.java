package tech.aurasoftware.peeklib.gui.action;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

public class CommandAction implements GuiAction {

    private final String command;

    public CommandAction(String command) {
        this.command = command;
    }

    @Override
    public void execute(Player player, InventoryClickEvent event) {
        String resolved = command.replace("%player%", player.getName());
        if (resolved.startsWith("[console]")) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), resolved.substring("[console]".length()).trim());
        } else {
            player.performCommand(resolved);
        }
    }
}
