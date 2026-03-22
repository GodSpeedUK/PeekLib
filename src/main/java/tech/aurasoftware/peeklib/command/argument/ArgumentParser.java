package tech.aurasoftware.peeklib.command.argument;

import java.util.List;

public interface ArgumentParser<T> {

    T parse(String input) throws ArgumentParseException;

    List<String> tabComplete(String partial);

    Class<T> getType();
}
