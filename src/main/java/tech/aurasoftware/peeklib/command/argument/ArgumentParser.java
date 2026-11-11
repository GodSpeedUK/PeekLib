package tech.aurasoftware.peeklib.command.argument;

import org.bukkit.command.CommandSender;

import java.util.List;

public interface ArgumentParser<T> {

    T parse(String input) throws ArgumentParseException;

    default List<String> tabComplete(String partial) {
        return List.of();
    }

    /**
     * The completions this sender may see. This is the one the command system calls; override it
     * when the answer depends on who is typing.
     */
    default List<String> tabComplete(CommandSender sender, String partial) {
        return tabComplete(partial);
    }

    Class<T> getType();
}
