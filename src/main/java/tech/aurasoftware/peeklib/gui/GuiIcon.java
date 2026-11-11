package tech.aurasoftware.peeklib.gui;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import tech.aurasoftware.peeklib.gui.action.GuiAction;
import tech.aurasoftware.peeklib.item.ItemTemplate;
import tech.aurasoftware.peeklib.utils.Placeholders;

import java.util.ArrayList;
import java.util.List;

/**
 * What one layout character, or one entry of a list, shows in a {@link TemplateGui} this time
 * it is drawn. Everything left alone comes from the config.
 */
public final class GuiIcon {

    final Placeholders placeholders = Placeholders.empty();
    final List<GuiAction> clicks = new ArrayList<>();
    String itemKey;
    ItemTemplate item;
    ItemStack base;
    Material material;
    boolean hidden;

    GuiIcon() {
    }

    /** Shows another item of the config's {@code items} instead, with its actions. */
    public GuiIcon item(String key) {
        this.itemKey = key;
        return this;
    }

    /** Shows an item that is not part of the GUI's config. */
    public GuiIcon item(ItemTemplate item) {
        this.item = item;
        return this;
    }

    /** Styles this stack with the configured name and lore, for icons such as player heads. */
    public GuiIcon base(ItemStack base) {
        this.base = base;
        return this;
    }

    /** Shows the configured item as another material. */
    public GuiIcon material(Material material) {
        this.material = material;
        return this;
    }

    public GuiIcon placeholder(String key, Object value) {
        placeholders.with(key, value);
        return this;
    }

    public GuiIcon placeholders(Placeholders values) {
        placeholders.withAll(values);
        return this;
    }

    /** Runs after the actions the config gives the item. */
    public GuiIcon onClick(GuiAction action) {
        clicks.add(action);
        return this;
    }

    public GuiIcon hide() {
        this.hidden = true;
        return this;
    }

    public GuiIcon visible(boolean visible) {
        this.hidden = !visible;
        return this;
    }
}
