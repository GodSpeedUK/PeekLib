package tech.aurasoftware.peeklib.config.serializer;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import tech.aurasoftware.peeklib.utils.Utils;

import java.util.*;
import java.util.stream.Collectors;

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

    @SuppressWarnings("unchecked")
    public static ItemStack deserialize(Map<String, Object> map) {
        Material material = Material.valueOf(((String) map.get("material")).toUpperCase());
        int amount = map.containsKey("amount") ? ((Number) map.get("amount")).intValue() : 1;

        ItemStack item = new ItemStack(material, amount);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        if (map.containsKey("name")) {
            meta.setDisplayName(Utils.colorize((String) map.get("name")));
        }

        if (map.containsKey("lore")) {
            List<String> lore = ((List<String>) map.get("lore")).stream()
                    .map(Utils::colorize)
                    .collect(Collectors.toList());
            meta.setLore(lore);
        }

        if (map.containsKey("customModelData")) {
            meta.setCustomModelData(((Number) map.get("customModelData")).intValue());
        }

        if (map.containsKey("enchantments")) {
            Map<String, Object> enchants = (Map<String, Object>) map.get("enchantments");
            enchants.forEach((key, value) -> {
                Enchantment ench = Enchantment.getByKey(org.bukkit.NamespacedKey.minecraft(key.toLowerCase()));
                if (ench != null) {
                    meta.addEnchant(ench, ((Number) value).intValue(), true);
                }
            });
        }

        if (map.containsKey("flags")) {
            List<String> flags = (List<String>) map.get("flags");
            flags.forEach(flag -> {
                try {
                    meta.addItemFlags(ItemFlag.valueOf(flag.toUpperCase()));
                } catch (IllegalArgumentException ignored) {
                }
            });
        }

        if (map.containsKey("unbreakable")) {
            meta.setUnbreakable((Boolean) map.get("unbreakable"));
        }

        item.setItemMeta(meta);
        return item;
    }
}
