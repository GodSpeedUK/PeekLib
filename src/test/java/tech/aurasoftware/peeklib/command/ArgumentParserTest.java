package tech.aurasoftware.peeklib.command;

import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.Test;
import tech.aurasoftware.peeklib.command.argument.ArgumentParser;
import tech.aurasoftware.peeklib.command.argument.BooleanParser;

import java.lang.reflect.Proxy;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ArgumentParserTest {

    private static CommandSender sender(boolean staff) {
        return (CommandSender) Proxy.newProxyInstance(ArgumentParserTest.class.getClassLoader(),
                new Class<?>[]{CommandSender.class},
                (proxy, method, args) -> method.getName().equals("hasPermission") ? staff : null);
    }

    private static final class ChannelParser implements ArgumentParser<String> {
        @Override
        public String parse(String input) {
            return input;
        }

        @Override
        public List<String> tabComplete(CommandSender sender, String partial) {
            return sender.hasPermission("chat.staff") ? List.of("global", "staff") : List.of("global");
        }

        @Override
        public Class<String> getType() {
            return String.class;
        }
    }

    @Test
    void aParserCanAnswerPerSender() {
        ChannelParser parser = new ChannelParser();
        assertEquals(List.of("global", "staff"), parser.tabComplete(sender(true), ""));
        assertEquals(List.of("global"), parser.tabComplete(sender(false), ""));
        assertEquals(List.of(), parser.tabComplete(""), "the sender-less overload is optional now");
    }

    @Test
    void aParserWrittenFor110IsAskedThroughTheNewOverload() {
        BooleanParser parser = new BooleanParser();
        assertEquals(parser.tabComplete("t"), parser.tabComplete(sender(false), "t"));
        assertEquals(List.of("true"), parser.tabComplete(sender(false), "t"));
    }
}
