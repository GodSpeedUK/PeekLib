package tech.aurasoftware.peeklib.gui.action;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import tech.aurasoftware.peeklib.utils.Utils;

public class MessageAction implements GuiAction {

    private final String message;

    public MessageAction(String message) {
        this.message = message;
    }

    @Override
    public void execute(Player player, InventoryClickEvent event) {
        player.sendMessage(Utils.colorize(message.replace("%player%", player.getName())));
    }
}
