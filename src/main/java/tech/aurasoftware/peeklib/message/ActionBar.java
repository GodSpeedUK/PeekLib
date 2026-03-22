package tech.aurasoftware.peeklib.message;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.entity.Player;
import tech.aurasoftware.peeklib.utils.Utils;

public class ActionBar {

    private ActionBar() {
    }

    public static void send(Player player, String message) {
        player.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText(Utils.colorize(message)));
    }

    public static void send(Iterable<? extends Player> players, String message) {
        var components = TextComponent.fromLegacyText(Utils.colorize(message));
        for (Player player : players) {
            player.spigot().sendMessage(ChatMessageType.ACTION_BAR, components);
        }
    }
}
