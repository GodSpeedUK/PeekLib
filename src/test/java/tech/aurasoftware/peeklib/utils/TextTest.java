package tech.aurasoftware.peeklib.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextTest {

    private static final String S = String.valueOf((char) 167);

    private static String plain(String input) {
        return PlainTextComponentSerializer.plainText().serialize(Text.parse(input));
    }

    private static String legacy(String input) {
        return LegacyComponentSerializer.legacySection().serialize(Text.parse(input));
    }

    @Test
    void emptyAndNull() {
        assertEquals(Component.empty(), Text.parse(null));
        assertEquals(Component.empty(), Text.parse(""));
    }

    @Test
    void plainTextSurvivesEverySyntax() {
        assertEquals("Hello world", plain("&6Hello &lworld"));
        assertEquals("Hello world", plain("<gold>Hello <bold>world"));
        assertEquals("Hello world", plain("#ff8800Hello &#00ff00world"));
    }

    @Test
    void legacyCodesBecomeColours() {
        assertTrue(legacy("&6Hi").contains(S + "6Hi"));
        assertTrue(legacy("&c&lHi").contains(S + "l"));
        assertTrue(legacy(S + "aHi").contains(S + "a"));
    }

    @Test
    void hexColoursWork() {
        String hex = LegacyComponentSerializer.builder().character((char) 167).hexColors().useUnusualXRepeatedCharacterHexFormat().build()
                .serialize(Text.parse("#ff8800Hi")).toLowerCase();
        assertTrue(hex.contains(S + "x" + S + "f" + S + "f" + S + "8" + S + "8" + S + "0" + S + "0"), hex);
    }

    @Test
    void miniMessageTagsWork() {
        assertEquals("Rainbow", plain("<rainbow>Rainbow</rainbow>"));
        assertTrue(legacy("<red>Hi").contains(S + "c"));
    }

    @Test
    void hexInsideMiniMessageTagsIsLeftToTheTag() {
        assertEquals("<white>Online: <#30343B> / <gradient:#00E5FF:#008CFF:#174BFF>play</gradient>",
                Text.toMiniMessage("<white>Online: <#30343B> / <gradient:#00E5FF:#008CFF:#174BFF>play</gradient>"));
        assertEquals("Online: 2 / 20", plain("<white>Online: 2<#30343B> / 20"));
        assertEquals("play.pvpmines.net", plain("<gradient:#00E5FF:#008CFF:#174BFF>play.pvpmines.net</gradient>"));
        assertEquals("Hi", plain("<color:#ff8800>Hi"));
    }

    @Test
    void conversionIsMiniMessage() {
        assertEquals("<reset><gold><bold>Hi", Text.toMiniMessage("&6&lHi"));
    }
}
