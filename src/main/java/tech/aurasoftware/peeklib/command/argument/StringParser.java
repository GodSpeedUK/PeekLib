package tech.aurasoftware.peeklib.command.argument;

import java.util.Collections;
import java.util.List;

public class StringParser implements ArgumentParser<String> {

    @Override
    public String parse(String input) {
        return input;
    }

    @Override
    public List<String> tabComplete(String partial) {
        return Collections.emptyList();
    }

    @Override
    public Class<String> getType() {
        return String.class;
    }
}
