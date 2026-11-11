package tech.aurasoftware.peeklib.gui;

import de.exlll.configlib.Configuration;
import tech.aurasoftware.peeklib.item.ItemTemplate;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One entry of a GUI's {@code items}, for config classes. See {@link GuiConfig}. A field left
 * {@code null} is not written to the file.
 */
@Configuration
public class GuiItemConfig {

    public String material = "STONE";
    public Integer amount;
    public String name;
    public List<String> lore;
    public Integer customModelData;
    public Map<String, Integer> enchantments;
    public List<String> flags;
    public Boolean unbreakable;
    public Boolean glow;
    public List<GuiActionConfig> actions;

    public GuiItemConfig() {
    }

    public GuiItemConfig(String material, String name, String... lore) {
        this.material = material;
        this.name = name;
        this.lore = lore.length == 0 ? null : new ArrayList<>(List.of(lore));
    }

    public GuiItemConfig amount(int amount) {
        this.amount = amount;
        return this;
    }

    public GuiItemConfig customModelData(int customModelData) {
        this.customModelData = customModelData;
        return this;
    }

    public GuiItemConfig enchant(String key, int level) {
        if (enchantments == null) {
            enchantments = new LinkedHashMap<>();
        }
        enchantments.put(key, level);
        return this;
    }

    public GuiItemConfig flags(String... flags) {
        this.flags = new ArrayList<>(List.of(flags));
        return this;
    }

    public GuiItemConfig unbreakable() {
        this.unbreakable = true;
        return this;
    }

    public GuiItemConfig glow() {
        this.glow = true;
        return this;
    }

    public GuiItemConfig action(String type) {
        return action(type, null);
    }

    public GuiItemConfig action(String type, String value) {
        if (actions == null) {
            actions = new ArrayList<>();
        }
        actions.add(new GuiActionConfig(type, value));
        return this;
    }

    public ItemTemplate toTemplate() {
        ItemTemplate.Builder builder = ItemTemplate.builder(material).name(name);
        if (amount != null) builder.amount(amount);
        if (lore != null) builder.lore(lore);
        if (customModelData != null) builder.customModelData(customModelData);
        if (enchantments != null) enchantments.forEach(builder::enchant);
        if (flags != null) flags.forEach(builder::flag);
        if (unbreakable != null) builder.unbreakable(unbreakable);
        if (glow != null) builder.glow(glow);
        return builder.build();
    }

    List<Map<String, Object>> actionMaps() {
        List<Map<String, Object>> maps = new ArrayList<>();
        if (actions != null) {
            actions.forEach(action -> maps.add(action.toMap()));
        }
        return maps;
    }
}
