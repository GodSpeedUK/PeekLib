package tech.aurasoftware.peeklib.item;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import tech.aurasoftware.peeklib.utils.Placeholders;
import tech.aurasoftware.peeklib.utils.Utils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * An item as it is written in config: its name and lore are kept as written and only turned
 * into text when the item is built, so each build can fill in its own placeholders.
 *
 * <p>Keys: {@code material}, {@code amount}, {@code name}, {@code lore}, {@code customModelData},
 * {@code enchantments}, {@code flags}, {@code unbreakable}, {@code glow}.
 * {@code custom-model-data} is read as well.
 */
public final class ItemTemplate {

    private final String material;
    private final int amount;
    private final String name;
    private final List<String> lore;
    private final int customModelData;
    private final Map<String, Integer> enchantments;
    private final List<String> flags;
    private final boolean unbreakable;
    private final boolean glow;

    private ItemTemplate(Builder builder) {
        this.material = builder.material;
        this.amount = builder.amount;
        this.name = builder.name;
        this.lore = List.copyOf(builder.lore);
        this.customModelData = builder.customModelData;
        this.enchantments = Collections.unmodifiableMap(new LinkedHashMap<>(builder.enchantments));
        this.flags = List.copyOf(builder.flags);
        this.unbreakable = builder.unbreakable;
        this.glow = builder.glow;
    }

    public static Builder builder(String material) {
        return new Builder(material);
    }

    public static ItemTemplate fromConfig(ConfigurationSection section) {
        return fromMap(section.getValues(false));
    }

    public static ItemTemplate fromMap(Map<String, ?> map) {
        Builder builder = new Builder(map.get("material") == null ? "STONE" : String.valueOf(map.get("material")));
        if (map.get("amount") instanceof Number amount) builder.amount(amount.intValue());
        if (map.get("name") != null) builder.name(String.valueOf(map.get("name")));
        Object lore = map.get("lore");
        if (lore instanceof List<?> lines) {
            lines.forEach(line -> builder.lore.add(String.valueOf(line)));
        } else if (lore != null) {
            builder.lore.add(String.valueOf(lore));
        }
        Object modelData = map.get("customModelData") != null ? map.get("customModelData") : map.get("custom-model-data");
        if (modelData instanceof Number data) {
            builder.customModelData(data.intValue());
        }
        Object enchantments = map.get("enchantments");
        if (enchantments instanceof ConfigurationSection section) {
            enchantments = section.getValues(false);
        }
        if (enchantments instanceof Map<?, ?> levels) {
            levels.forEach((key, level) -> {
                if (level instanceof Number number) builder.enchant(String.valueOf(key), number.intValue());
            });
        }
        if (map.get("flags") instanceof List<?> flags) {
            flags.forEach(flag -> builder.flag(String.valueOf(flag)));
        }
        builder.unbreakable(Boolean.TRUE.equals(map.get("unbreakable")));
        builder.glow(Boolean.TRUE.equals(map.get("glow")));
        return builder.build();
    }

    /** Builds the item with its text colourised and no placeholders filled in. */
    public ItemStack build() {
        return build(Utils::colorize);
    }

    /** Builds the item with its text colourised and the placeholders filled in after that. */
    public ItemStack build(Placeholders placeholders) {
        return build(text -> placeholders.apply(Utils.colorize(text)));
    }

    /**
     * @param text turns the configured name and each lore line into what the player sees
     */
    public ItemStack build(UnaryOperator<String> text) {
        return decorate(new ItemStack(resolveMaterial()), text);
    }

    /** Builds the item with another material, for icons whose material is decided by data. */
    public ItemStack buildAs(Material material, UnaryOperator<String> text) {
        return decorate(new ItemStack(material), text);
    }

    /** Styles a copy of a prepared stack, such as a player head. Its material is kept. */
    public ItemStack applyTo(ItemStack base, UnaryOperator<String> text) {
        return decorate(base.clone(), text);
    }

    /**
     * @throws IllegalArgumentException when the configured material is not an item
     */
    public Material resolveMaterial() {
        Material resolved = material == null ? null : Material.matchMaterial(material);
        if (resolved == null) {
            throw new IllegalArgumentException("Unknown material '" + material + "'");
        }
        return resolved;
    }

    private ItemStack decorate(ItemStack stack, UnaryOperator<String> text) {
        stack.setAmount(Math.max(1, amount));
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return stack;
        }
        if (name != null && !name.isEmpty()) {
            meta.setDisplayName(text.apply(name));
        }
        if (!lore.isEmpty()) {
            List<String> lines = new ArrayList<>(lore.size());
            lore.forEach(line -> lines.add(text.apply(line)));
            meta.setLore(lines);
        }
        if (customModelData > 0) {
            meta.setCustomModelData(customModelData);
        }
        enchantments.forEach((key, level) -> {
            Enchantment enchantment = Enchantment.getByKey(NamespacedKey.minecraft(key.toLowerCase(Locale.ROOT)));
            if (enchantment != null) {
                meta.addEnchant(enchantment, level, true);
            }
        });
        for (String flag : flags) {
            try {
                meta.addItemFlags(ItemFlag.valueOf(flag.toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException ignored) {
            }
        }
        if (unbreakable) {
            meta.setUnbreakable(true);
        }
        if (glow) {
            ItemBuilder.applyGlow(meta);
        }
        stack.setItemMeta(meta);
        return stack;
    }

    public String getMaterial() {
        return material;
    }

    public int getAmount() {
        return amount;
    }

    public String getName() {
        return name;
    }

    public List<String> getLore() {
        return lore;
    }

    public int getCustomModelData() {
        return customModelData;
    }

    public boolean isGlow() {
        return glow;
    }

    public static final class Builder {

        private final String material;
        private int amount = 1;
        private String name;
        private final List<String> lore = new ArrayList<>();
        private int customModelData;
        private final Map<String, Integer> enchantments = new LinkedHashMap<>();
        private final List<String> flags = new ArrayList<>();
        private boolean unbreakable;
        private boolean glow;

        private Builder(String material) {
            this.material = material;
        }

        public Builder amount(int amount) {
            this.amount = amount;
            return this;
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder lore(List<String> lines) {
            lore.clear();
            lore.addAll(lines);
            return this;
        }

        public Builder lore(String... lines) {
            return lore(List.of(lines));
        }

        public Builder customModelData(int customModelData) {
            this.customModelData = customModelData;
            return this;
        }

        /**
         * @param key the enchantment's vanilla key, such as {@code sharpness}
         */
        public Builder enchant(String key, int level) {
            enchantments.put(key, level);
            return this;
        }

        /**
         * @param flag an {@link ItemFlag} name
         */
        public Builder flag(String flag) {
            flags.add(flag);
            return this;
        }

        public Builder unbreakable(boolean unbreakable) {
            this.unbreakable = unbreakable;
            return this;
        }

        public Builder glow(boolean glow) {
            this.glow = glow;
            return this;
        }

        public ItemTemplate build() {
            return new ItemTemplate(this);
        }
    }
}
