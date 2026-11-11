package tech.aurasoftware.peeklib.gui.action;

import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class SoundAction implements GuiAction {

    private static Map<String, String> keysByName;

    private final Sound sound;
    private final String key;
    private final float volume;
    private final float pitch;

    public SoundAction(Sound sound) {
        this(sound, 1.0f, 1.0f);
    }

    public SoundAction(Sound sound, float volume, float pitch) {
        this.sound = sound;
        this.key = null;
        this.volume = volume;
        this.pitch = pitch;
    }

    /**
     * @param key a sound key such as {@code entity.player.levelup}; resource-pack sounds work too
     *            ({@code mypack:custom.ding})
     */
    public SoundAction(String key, float volume, float pitch) {
        this.sound = null;
        this.key = key;
        this.volume = volume;
        this.pitch = pitch;
    }

    /**
     * Turns a configured sound into its key. Accepts the key itself ({@code entity.player.levelup})
     * and the constant name ({@code ENTITY_PLAYER_LEVELUP}).
     *
     * @return the key, or {@code null} when a constant name is not a sound on this server
     */
    public static String keyOf(String name) {
        String trimmed = name.trim();
        if (trimmed.indexOf('.') >= 0 || trimmed.indexOf(':') >= 0) {
            return trimmed.toLowerCase(Locale.ROOT);
        }
        return keysByName().get(trimmed.toUpperCase(Locale.ROOT));
    }

    // Sound is an enum on older servers and an interface on newer ones; the registry, read as
    // Keyed, is the same on both.
    private static synchronized Map<String, String> keysByName() {
        if (keysByName == null) {
            Map<String, String> names = new HashMap<>();
            Registry<? extends Keyed> sounds = Registry.SOUNDS;
            sounds.stream().forEach(entry -> {
                NamespacedKey soundKey = entry.getKey();
                names.put(soundKey.getKey().replace('.', '_').toUpperCase(Locale.ROOT), soundKey.toString());
            });
            keysByName = names;
        }
        return keysByName;
    }

    @Override
    public void execute(Player player, InventoryClickEvent event) {
        if (sound != null) {
            player.playSound(player.getLocation(), sound, volume, pitch);
        } else {
            player.playSound(player.getLocation(), key, volume, pitch);
        }
    }
}
