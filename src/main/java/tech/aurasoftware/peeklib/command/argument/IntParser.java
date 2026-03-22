package tech.aurasoftware.peeklib.command.argument;

import java.util.Collections;
import java.util.List;

public class IntParser implements ArgumentParser<Integer> {

    @Override
    public Integer parse(String input) throws ArgumentParseException {
        try {
            return Integer.parseInt(input);
        } catch (NumberFormatException e) {
            throw new ArgumentParseException("'" + input + "' is not a valid integer.");
        }
    }

    @Override
    public List<String> tabComplete(String partial) {
        return Collections.emptyList();
    }

    @Override
    public Class<Integer> getType() {
        return Integer.class;
    }
}
