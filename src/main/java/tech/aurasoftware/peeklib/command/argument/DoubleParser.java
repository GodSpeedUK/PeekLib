package tech.aurasoftware.peeklib.command.argument;

import java.util.Collections;
import java.util.List;

public class DoubleParser implements ArgumentParser<Double> {

    @Override
    public Double parse(String input) throws ArgumentParseException {
        try {
            return Double.parseDouble(input);
        } catch (NumberFormatException e) {
            throw new ArgumentParseException("'" + input + "' is not a valid number.");
        }
    }

    @Override
    public List<String> tabComplete(String partial) {
        return Collections.emptyList();
    }

    @Override
    public Class<Double> getType() {
        return Double.class;
    }
}
