package tech.aurasoftware.peeklib.gui;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import tech.aurasoftware.peeklib.utils.Utils;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

public class Gui implements InventoryHolder {

    private final String title;
    private final int rows;
    private final Map<Integer, GuiItem> items;
    private final Map<UUID, Inventory> viewers = new HashMap<>();
    private Inventory inventory;
    private Consumer<Gui> renderer;
    private Consumer<Player> closeHandler;
    private boolean rendering;

    public Gui(String title, int rows) {
        this.title = Utils.colorize(title);
        this.rows = Math.max(1, Math.min(6, rows));
        this.items = new HashMap<>();
    }

    /** Sets a slot. While the GUI is open the change shows at once. */
    public Gui setItem(int slot, GuiItem item) {
        items.put(slot, item);
        if (!rendering) {
            for (Inventory open : viewers.values()) {
                if (slot >= 0 && slot < open.getSize()) {
                    open.setItem(slot, item.getItemStack());
                }
            }
        }
        return this;
    }

    public Gui removeItem(int slot) {
        items.remove(slot);
        if (!rendering) {
            for (Inventory open : viewers.values()) {
                if (slot >= 0 && slot < open.getSize()) {
                    open.setItem(slot, null);
                }
            }
        }
        return this;
    }

    public Gui clear() {
        items.clear();
        if (!rendering) {
            viewers.values().forEach(Inventory::clear);
        }
        return this;
    }

    public GuiItem getItem(int slot) {
        return items.get(slot);
    }

    /**
     * Sets the code that fills this GUI. It runs on every {@link #open} and {@link #refresh},
     * each time starting from an empty GUI.
     */
    public Gui onRender(Consumer<Gui> renderer) {
        this.renderer = renderer;
        return this;
    }

    /**
     * Sets the code to run when a player stops looking at this GUI: they closed it, another
     * window replaced it, or they left the server.
     */
    public Gui onClose(Consumer<Player> closeHandler) {
        this.closeHandler = closeHandler;
        return this;
    }

    public void open(Player player) {
        runRender();
        Inventory opened = Bukkit.createInventory(this, rows * 9, getTitle());
        paint(opened);
        inventory = opened;
        // Recorded first: opening closes the window the player had, which may be this GUI's own
        viewers.put(player.getUniqueId(), opened);
        if (player.openInventory(opened) == null) {
            viewers.remove(player.getUniqueId(), opened);
        }
    }

    /** Redraws the GUI in place for everyone who has it open. */
    public void refresh() {
        runRender();
        viewers.values().forEach(this::paint);
    }

    /** Fills the item map. Called before the GUI is opened and on every refresh. */
    protected void render() {
        if (renderer != null) {
            items.clear();
            renderer.accept(this);
        }
    }

    private void runRender() {
        rendering = true;
        try {
            render();
        } finally {
            rendering = false;
        }
    }

    private void paint(Inventory target) {
        target.clear();
        for (Map.Entry<Integer, GuiItem> entry : items.entrySet()) {
            if (entry.getKey() >= 0 && entry.getKey() < target.getSize()) {
                target.setItem(entry.getKey(), entry.getValue().getItemStack());
            }
        }
    }

    void handleClose(Player player, Inventory closed) {
        if (viewers.remove(player.getUniqueId(), closed) && closeHandler != null) {
            closeHandler.accept(player);
        }
    }

    public boolean isViewing(Player player) {
        return viewers.containsKey(player.getUniqueId());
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
