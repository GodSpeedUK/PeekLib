package tech.aurasoftware.peeklib.gui;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import tech.aurasoftware.peeklib.utils.Utils;

import java.util.HashMap;
import java.util.Map;

public class Gui implements InventoryHolder {

    private final String title;
    private final int rows;
    private final Map<Integer, GuiItem> items;
    private Inventory inventory;

    public Gui(String title, int rows) {
        this.title = Utils.colorize(title);
        this.rows = rows;
        this.items = new HashMap<>();
    }

    public Gui setItem(int slot, GuiItem item) {
        items.put(slot, item);
        return this;
    }

    public GuiItem getItem(int slot) {
        return items.get(slot);
    }

    public void open(Player player) {
        inventory = Bukkit.createInventory(this, rows * 9, title);
        for (Map.Entry<Integer, GuiItem> entry : items.entrySet()) {
            if (entry.getKey() < inventory.getSize()) {
                inventory.setItem(entry.getKey(), entry.getValue().getItemStack());
            }
        }
        player.openInventory(inventory);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public String getTitle() {
        return title;
    }

    public int getRows() {
        return rows;
    }

    public Map<Integer, GuiItem> getItems() {
        return items;
    }
}
