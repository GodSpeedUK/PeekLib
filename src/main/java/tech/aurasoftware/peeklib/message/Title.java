package tech.aurasoftware.peeklib.message;

import org.bukkit.entity.Player;
import tech.aurasoftware.peeklib.utils.Utils;

public class Title {

    private Title() {
    }

    public static void send(Player player, String title, String subtitle) {
        send(player, title, subtitle, 10, 70, 20);
    }

    public static void send(Player player, String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        player.sendTitle(
                Utils.colorize(title),
                Utils.colorize(subtitle),
                fadeIn, stay, fadeOut
        );
    }

    public static void send(Iterable<? extends Player> players, String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        String colorizedTitle = Utils.colorize(title);
        String colorizedSubtitle = Utils.colorize(subtitle);
        for (Player player : players) {
            player.sendTitle(colorizedTitle, colorizedSubtitle, fadeIn, stay, fadeOut);
        }
    }

    public static void clear(Player player) {
        player.resetTitle();
    }
}
