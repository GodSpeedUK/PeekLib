package tech.aurasoftware.peeklib.command.argument;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;

public class PlayerParser implements ArgumentParser<Player> {

    @Override
    public Player parse(String input) throws ArgumentParseException {
        Player player = Bukkit.getPlayerExact(input);
        if (player == null) {
            throw new ArgumentParseException("Player '" + input + "' is not online.");
        }
        return player;
    }

    @Override
    public List<String> tabComplete(String partial) {
        String lower = partial.toLowerCase();
        return Bukkit.getOnlinePlayers().stream()
                .map(Player::getName)
                .filter(name -> name.toLowerCase().startsWith(lower))
                .toList();
    }

    @Override
    public Class<Player> getType() {
        return Player.class;
    }
}
