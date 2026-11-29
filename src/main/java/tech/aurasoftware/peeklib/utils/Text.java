package tech.aurasoftware.peeklib.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns a configured string into an Adventure {@link Component}.
 *
 * <p>Three syntaxes can be mixed in one string, so files written for {@link Utils#colorize}
 * keep working: MiniMessage tags ({@code <gradient:gold:yellow>}, {@code <rainbow>},
 * {@code <#ff8800>}), legacy {@code &} codes ({@code &6&l}) and {@code #RRGGBB} / {@code &#RRGGBB}
 * hex colours. A legacy colour code resets earlier formatting, as it does in the game's chat.
 */
public final class Text {

    private static final MiniMessage MINI = MiniMessage.miniMessage();

    private static final char SECTION = (char) 167;
    /**
     * {@code &#RRGGBB}, or a bare {@code #RRGGBB} that is not part of a MiniMessage tag: a hex colour
     * right after {@code <} or {@code :} ({@code <#30343B>}, {@code <gradient:#00E5FF:#008CFF>},
     * {@code <color:#ff8800>}) belongs to the tag and is left alone.
     */
    private static final Pattern HEX = Pattern.compile("&#([a-fA-F0-9]{6})|(?<![<:])#([a-fA-F0-9]{6})");
    private static final Pattern LEGACY = Pattern.compile("&([0-9a-fk-orA-FK-OR])");

    private static final String[] COLOR_TAGS = {
            "black", "dark_blue", "dark_green", "dark_aqua", "dark_red", "dark_purple", "gold", "gray",
            "dark_gray", "blue", "green", "aqua", "red", "light_purple", "yellow", "white"};

    private Text() {
    }

    /** The component for a string; {@code null} and the empty string give {@link Component#empty()}. */
    public static Component parse(String input) {
        if (input == null || input.isEmpty()) {
            return Component.empty();
        }
        return MINI.deserialize(toMiniMessage(input));
    }

    /**
     * The MiniMessage form of a string that may use legacy codes. Exposed so the conversion can be
     * tested without a server.
     */
    public static String toMiniMessage(String input) {
        String text = input.replace(SECTION, '&');

        Matcher hex = HEX.matcher(text);
        text = hex.replaceAll(result -> "<reset><#"
                + (result.group(1) != null ? result.group(1) : result.group(2)) + ">");

        Matcher legacy = LEGACY.matcher(text);
        return legacy.replaceAll(result -> Matcher.quoteReplacement(legacyTag(result.group(1).charAt(0))));
    }

    private static String legacyTag(char code) {
        char c = Character.toLowerCase(code);
        int colour = Character.digit(c, 16);
        if (colour >= 0) {
            return "<reset><" + COLOR_TAGS[colour] + ">";
        }
        return switch (c) {
            case 'k' -> "<obfuscated>";
            case 'l' -> "<bold>";
            case 'm' -> "<strikethrough>";
            case 'n' -> "<underlined>";
            case 'o' -> "<italic>";
            default -> "<reset>";
        };
    }
}
