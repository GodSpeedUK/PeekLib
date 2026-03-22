package tech.aurasoftware.peeklib.command.argument;

import java.util.List;

public class BooleanParser implements ArgumentParser<Boolean> {

    private static final List<String> OPTIONS = List.of("true", "false");

    @Override
    public Boolean parse(String input) throws ArgumentParseException {
        return switch (input.toLowerCase()) {
            case "true", "yes", "1" -> true;
            case "false", "no", "0" -> false;
            default -> throw new ArgumentParseException("'" + input + "' is not a valid boolean (true/false).");
        };
    }

    @Override
    public List<String> tabComplete(String partial) {
        String lower = partial.toLowerCase();
        return OPTIONS.stream()
                .filter(o -> o.startsWith(lower))
                .toList();
    }

    @Override
    public Class<Boolean> getType() {
        return Boolean.class;
    }
}
