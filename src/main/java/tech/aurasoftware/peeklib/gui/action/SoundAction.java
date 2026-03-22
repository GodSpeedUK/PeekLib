package tech.aurasoftware.peeklib.gui.action;

import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

public class SoundAction implements GuiAction {

    private final Sound sound;
    private final float volume;
    private final float pitch;

    public SoundAction(Sound sound) {
        this(sound, 1.0f, 1.0f);
    }

    public SoundAction(Sound sound, float volume, float pitch) {
        this.sound = sound;
        this.volume = volume;
        this.pitch = pitch;
    }

    @Override
    public void execute(Player player, InventoryClickEvent event) {
        player.playSound(player.getLocation(), sound, volume, pitch);
    }
}
