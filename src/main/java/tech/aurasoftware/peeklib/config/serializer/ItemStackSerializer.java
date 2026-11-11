package tech.aurasoftware.peeklib.config.serializer;

import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import tech.aurasoftware.peeklib.item.ItemTemplate;

import java.util.LinkedHashMap;
import java.util.Map;

public class ItemStackSerializer {

    private ItemStackSerializer() {
    }

    public static Map<String, Object> serialize(ItemStack item) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("material", item.getType().name());
        map.put("amount", item.getAmount());

        if (item.hasItemMeta()) {
            ItemMeta meta = item.getItemMeta();
            if (meta.hasDisplayName()) {
                map.put("name", meta.getDisplayName());
            }
            if (meta.hasLore()) {
                map.put("lore", meta.getLore());
            }
            if (meta.hasCustomModelData()) {
                map.put("customModelData", meta.getCustomModelData());
            }
            if (!meta.getEnchants().isEmpty()) {
                Map<String, Integer> enchants = new LinkedHashMap<>();
                meta.getEnchants().forEach((ench, level) -> enchants.put(ench.getKey().getKey(), level));
                map.put("enchantments", enchants);
            }
            if (!meta.getItemFlags().isEmpty()) {
                map.put("flags", meta.getItemFlags().stream().map(ItemFlag::name).toList());
            }
            if (meta.isUnbreakable()) {
                map.put("unbreakable", true);
            }
        }

        return map;
    }

    /**
     * Builds an item from its map form. Reads the same keys as {@link ItemTemplate}.
     *
     * @throws IllegalArgumentException when the material is not an item
     */
    public static ItemStack deserialize(Map<String, Object> map) {
        return ItemTemplate.fromMap(map).build();
    }
}
