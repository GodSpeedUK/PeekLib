package tech.aurasoftware.peeklib.gui;

import org.bukkit.inventory.ItemStack;
import tech.aurasoftware.peeklib.gui.action.GuiAction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class GuiItem {

    private final ItemStack itemStack;
    private final List<GuiAction> actions;

    public GuiItem(ItemStack itemStack) {
        this.itemStack = itemStack;
        this.actions = new ArrayList<>();
    }

    public GuiItem(ItemStack itemStack, List<GuiAction> actions) {
        this.itemStack = itemStack;
        this.actions = new ArrayList<>(actions);
    }

    public GuiItem addAction(GuiAction action) {
        actions.add(action);
        return this;
    }

    public ItemStack getItemStack() {
        return itemStack;
    }

    public List<GuiAction> getActions() {
        return Collections.unmodifiableList(actions);
    }
}
