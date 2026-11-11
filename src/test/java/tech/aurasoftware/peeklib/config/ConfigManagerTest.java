package tech.aurasoftware.peeklib.config;

import de.exlll.configlib.Configuration;
import de.exlll.configlib.NameFormatters;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tech.aurasoftware.peeklib.gui.GuiConfig;
import tech.aurasoftware.peeklib.gui.GuiItemConfig;
import tech.aurasoftware.peeklib.gui.GuiTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigManagerTest {

    @Configuration
    static class Settings {
        public String serverName = "My Server";
        public int maxPlayers = 100;
    }

    @Configuration
    static class FriendsGui extends GuiConfig {
        public String online = "&bOnline";

        FriendsGui() {
            super("Mine Friends", 3);
            item("i", new GuiItemConfig("BOOK", "&dCo-op", "&fline").customModelData(110));
            item("f", new GuiItemConfig("PLAYER_HEAD", "%name%"));
            item("b", new GuiItemConfig("ARROW", "&bBack").action("command", "mine").action("close"));
            layout("    i    ", " fffffff ", "b        ");
        }
    }

    @TempDir
    Path folder;

    @Test
    void keysAreFieldNamesByDefault() throws IOException {
        Path file = folder.resolve("config.yml");
        new ConfigManager(null).load(Settings.class, file);
        assertTrue(Files.readString(file).contains("serverName: My Server"));
    }

    @Test
    void aNameFormatterIsKeptForSaveAndReload() throws IOException {
        Path file = folder.resolve("config.yml");
        ConfigManager manager = new ConfigManager(null);
        Settings settings = manager.load(Settings.class, file,
                builder -> builder.setNameFormatter(NameFormatters.LOWER_KEBAB_CASE));
        assertTrue(Files.readString(file).contains("server-name: My Server"));

        settings.maxPlayers = 200;
        manager.save(settings);
        String saved = Files.readString(file);
        assertTrue(saved.contains("max-players: 200"), saved);
        assertFalse(saved.contains("maxPlayers"), saved);

        assertEquals(200, manager.reload(Settings.class).maxPlayers);
    }

    @Test
    void aGuiConfigWritesTheFileTheGuiLoaderReads() throws IOException {
        Path file = folder.resolve("guis/friends.yml");
        FriendsGui gui = new ConfigManager(null).load(FriendsGui.class, file);

        String written = Files.readString(file);
        assertTrue(written.contains("customModelData: 110"), written);
        assertTrue(written.contains("online: '&bOnline'"), written);
        assertFalse(written.contains("amount"), "fields left null are not written: " + written);
        assertFalse(written.contains("glow"), written);

        GuiTemplate template = gui.toTemplate();
        assertEquals("Mine Friends", template.getTitle());
        assertEquals(List.of(10, 11, 12, 13, 14, 15, 16), template.getSlots('f'));
        assertEquals(110, template.getItem('i').getCustomModelData());
        assertEquals(2, template.getActions("b").size());
    }
}
