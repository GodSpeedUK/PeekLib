package tech.aurasoftware.peeklib.gui.action;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import tech.aurasoftware.peeklib.gui.Gui;
import tech.aurasoftware.peeklib.gui.GuiManager;

public class OpenGuiAction implements GuiAction {

    private final String guiName;
    private final GuiManager guiManager;

    public OpenGuiAction(String guiName, GuiManager guiManager) {
        this.guiName = guiName;
        this.guiManager = guiManager;
    }

    @Override
    public void execute(Player player, InventoryClickEvent event) {
        Gui gui = guiManager.getGui(guiName);
        if (gui != null) {
            gui.open(player);
        }
    }
}
