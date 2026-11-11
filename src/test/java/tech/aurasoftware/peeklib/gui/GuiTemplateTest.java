package tech.aurasoftware.peeklib.gui;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import tech.aurasoftware.peeklib.gui.action.CloseAction;
import tech.aurasoftware.peeklib.gui.action.CommandAction;
import tech.aurasoftware.peeklib.gui.action.SoundAction;
import tech.aurasoftware.peeklib.item.ItemTemplate;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GuiTemplateTest {

    private static final String FRIENDS = """
            title: 'Friends of %player%'
            rows: 3
            items:
              i:
                material: BOOK
                name: '&dCo-op'
                customModelData: 110
              f:
                material: PLAYER_HEAD
                name: '%name%'
                lore:
                - 'Status: %status%'
              b:
                material: ARROW
                actions:
                - type: sound
                  value: ui.button.click
                  volume: 0.5
                - type: command
                  value: mine
                - type: close
              empty:
                material: GRAY_DYE
                glow: true
            layout:
            - '    i    '
            - ' fffffff '
            - 'b        '
            - 'xxxxxxxxx'
            """;

    private static GuiTemplate friends() throws InvalidConfigurationException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString(FRIENDS);
        return GuiTemplate.fromConfig(yaml);
    }

    @Test
    void readsTitleRowsAndLayout() throws InvalidConfigurationException {
        GuiTemplate template = friends();
        assertEquals("Friends of %player%", template.getTitle());
        assertEquals(3, template.getRows());
        assertEquals(List.of('i', 'f', 'b', 'x'), List.copyOf(template.getKeys()));
        assertEquals(List.of(10, 11, 12, 13, 14, 15, 16), template.getSlots('f'));
        assertEquals(List.of(), template.getSlots('x'), "a layout row below the last row has no slots");
    }

    @Test
    void keepsItemTextAsWritten() throws InvalidConfigurationException {
        GuiTemplate template = friends();
        ItemTemplate friend = template.getItem('f');
        assertEquals("%name%", friend.getName());
        assertEquals(List.of("Status: %status%"), friend.getLore());
        assertEquals(110, template.getItem('i').getCustomModelData());
        assertNull(template.getItem('x'));
    }

    @Test
    void anItemWithALongerKeyIsANamedLook() throws InvalidConfigurationException {
        GuiTemplate template = friends();
        assertTrue(template.getItem("empty").isGlow());
        assertEquals(List.of(), template.getSlots('e'));
    }

    @Test
    void readsActionsInOrder() throws InvalidConfigurationException {
        GuiTemplate template = friends();
        assertEquals(3, template.getActions("b").size());
        assertInstanceOf(SoundAction.class, template.getActions("b").get(0));
        assertInstanceOf(CommandAction.class, template.getActions("b").get(1));
        assertInstanceOf(CloseAction.class, template.getActions("b").get(2));
        assertEquals(List.of(), template.getActions("i"));
    }

    @Test
    void anUnknownMaterialNamesTheItem() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> GuiTemplate.builder()
                .title("Shop")
                .item("s", ItemTemplate.builder("NOT_A_BLOCK").build())
                .build());
        assertTrue(error.getMessage().contains("item 's'"), error.getMessage());
        assertTrue(error.getMessage().contains("NOT_A_BLOCK"), error.getMessage());
    }

    @Test
    void rowsStayInsideAChest() {
        assertEquals(6, GuiTemplate.builder().rows(9).build().getRows());
        assertEquals(1, GuiTemplate.builder().rows(0).build().getRows());
    }

    @Test
    void customModelDataIsReadInBothSpellings() {
        assertEquals(7, ItemTemplate.fromMap(Map.of("material", "STONE", "customModelData", 7)).getCustomModelData());
        assertEquals(7, ItemTemplate.fromMap(Map.of("material", "STONE", "custom-model-data", 7)).getCustomModelData());
    }

    @Test
    void pagesCoverEveryEntry() {
        assertEquals(1, TemplateGui.pageCount(0, 7));
        assertEquals(1, TemplateGui.pageCount(7, 7));
        assertEquals(2, TemplateGui.pageCount(8, 7));
        assertEquals(1, TemplateGui.pageCount(8, 0), "a list without slots has one empty page");
        assertEquals(1, TemplateGui.clampPage(5, 2));
        assertEquals(0, TemplateGui.clampPage(-1, 2));
    }

    @Test
    void aSoundCanBeGivenByKey() {
        assertEquals("entity.player.levelup", SoundAction.keyOf(" Entity.Player.LevelUp "));
        assertEquals("mypack:custom.ding", SoundAction.keyOf("mypack:custom.ding"));
    }
}
