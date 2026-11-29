package tech.aurasoftware.peeklib.gui;

import org.bukkit.inventory.ItemStack;
import tech.aurasoftware.peeklib.item.ItemTemplate;
import tech.aurasoftware.peeklib.utils.Placeholders;
import tech.aurasoftware.peeklib.utils.Utils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/**
 * A {@link GuiTemplate} drawn for one viewer. Made by {@link GuiTemplate#create(Consumer)}.
 *
 * <p>Every character of the layout shows its configured item unless the renderer says
 * otherwise through {@link #icon}, {@link #list} or {@link #pager}. Text is colourised first and
 * placeholders are filled in after that, so a value is shown exactly as it is given.
 */
public final class TemplateGui extends Gui {

    private record ListBinding<T>(List<T> entries, BiConsumer<T, GuiIcon> each) {
    }

    private record Pager(char listKey, int step) {
    }

    private final GuiTemplate template;
    private final Consumer<TemplateGui> renderer;
    private final Placeholders placeholders = Placeholders.empty();
    private final Map<Character, GuiIcon> icons = new HashMap<>();
    private final Map<Character, ListBinding<?>> lists = new HashMap<>();
    private final Map<Character, String> emptyItems = new HashMap<>();
    private final Map<Character, Integer> emptySlots = new HashMap<>();
    private final Map<Character, Pager> pagers = new HashMap<>();
    private final Map<Character, Integer> pages = new HashMap<>();
    private UnaryOperator<String> textProcessor = UnaryOperator.identity();

    TemplateGui(GuiTemplate template, Consumer<TemplateGui> renderer) {
        super(template.getTitle(), template.getRows());
        this.template = template;
        this.renderer = renderer;
    }

    public GuiTemplate getTemplate() {
        return template;
    }

    /** A placeholder for the title and every item. */
    public TemplateGui placeholder(String key, Object value) {
        placeholders.with(key, value);
        return this;
    }

    public TemplateGui placeholders(Placeholders values) {
        placeholders.withAll(values);
        return this;
    }

    /**
     * Sets a step that every configured text goes through before it is colourised, for example
     * to resolve another plugin's placeholders. It is kept across refreshes.
     */
    public TemplateGui textProcessor(UnaryOperator<String> textProcessor) {
        this.textProcessor = textProcessor == null ? UnaryOperator.identity() : textProcessor;
        return this;
    }

    /** What a layout character shows this time, in every slot it occupies. */
    public GuiIcon icon(char key) {
        return icons.computeIfAbsent(key, unused -> new GuiIcon());
    }

    /**
     * Shows a list in the slots of a layout character, one page at a time.
     *
     * @param each sets up the icon of one entry; the configured item of {@code key} is its look
     */
    public <T> TemplateGui list(char key, List<T> entries, BiConsumer<T, GuiIcon> each) {
        lists.put(key, new ListBinding<>(List.copyOf(entries), each));
        return this;
    }

    /** Names the item shown in the middle of a list's slots while the list is empty. */
    public TemplateGui whenEmpty(char listKey, String itemKey) {
        emptyItems.put(listKey, itemKey);
        emptySlots.remove(listKey);
        return this;
    }

    /**
     * Names the item shown while a list is empty and the inventory slot it goes in, which need
     * not be one of the list's own slots (a menu drawn over a resource-pack background puts it
     * where the background has room for it).
     */
    public TemplateGui whenEmpty(char listKey, String itemKey, int slot) {
        emptyItems.put(listKey, itemKey);
        emptySlots.put(listKey, slot);
        return this;
    }

    /**
     * Makes two layout characters the page arrows of a list. An arrow is only shown when there
     * is a page to go to; its item gets {@code %page%}, the number of that page, and
     * {@code %pages%}.
     */
    public TemplateGui pager(char listKey, char previousKey, char nextKey) {
        pagers.put(previousKey, new Pager(listKey, -1));
        pagers.put(nextKey, new Pager(listKey, 1));
        return this;
    }

    /** The page of a list being shown, counted from 0. */
    public int getPage(char listKey) {
        return clampPage(pages.getOrDefault(listKey, 0), getPageCount(listKey));
    }

    public int getPageCount(char listKey) {
        ListBinding<?> list = lists.get(listKey);
        return list == null ? 1 : pageCount(list.entries().size(), template.getSlots(listKey).size());
    }

    /** Chooses the page of a list. Shown from the next {@link #refresh()}. */
    public TemplateGui setPage(char listKey, int page) {
        pages.put(listKey, Math.max(0, page));
        return this;
    }

    static int pageCount(int entries, int perPage) {
        return perPage <= 0 ? 1 : Math.max(1, (entries + perPage - 1) / perPage);
    }

    static int clampPage(int page, int pages) {
        return Math.max(0, Math.min(page, pages - 1));
    }

    @Override
    public String getTitle() {
        return text(template.getTitle(), placeholders);
    }

    @Override
    protected void render() {
        getItems().clear();
        placeholders.clear();
        icons.clear();
        lists.clear();
        emptyItems.clear();
        emptySlots.clear();
        pagers.clear();
        if (renderer != null) {
            renderer.accept(this);
        }

        for (char key : template.getKeys()) {
            List<Integer> slots = template.getSlots(key);
            ListBinding<?> list = lists.get(key);
            if (list != null) {
                drawList(key, slots, list);
                continue;
            }
            Pager pager = pagers.get(key);
            if (pager != null && !preparePager(key, pager)) {
                continue;
            }
            draw(slots, icons.get(key), String.valueOf(key));
        }
    }

    private boolean preparePager(char key, Pager pager) {
        int target = getPage(pager.listKey()) + pager.step();
        int pageCount = getPageCount(pager.listKey());
        if (target < 0 || target >= pageCount) {
            return false;
        }
        icon(key).placeholder("page", target + 1).placeholder("pages", pageCount)
                .onClick((player, event) -> {
                    setPage(pager.listKey(), target);
                    refresh();
                });
        return true;
    }

    private <T> void drawList(char key, List<Integer> slots, ListBinding<T> list) {
        if (slots.isEmpty()) {
            return;
        }
        if (list.entries().isEmpty()) {
            String emptyItem = emptyItems.get(key);
            if (emptyItem != null) {
                Integer slot = emptySlots.get(key);
                draw(List.of(slot != null ? slot : slots.get(slots.size() / 2)), new GuiIcon(), emptyItem);
            }
            return;
        }
        int first = getPage(key) * slots.size();
        for (int i = 0; i < slots.size() && first + i < list.entries().size(); i++) {
            GuiIcon icon = new GuiIcon();
            list.each().accept(list.entries().get(first + i), icon);
            draw(List.of(slots.get(i)), icon, String.valueOf(key));
        }
    }

    private void draw(List<Integer> slots, GuiIcon icon, String defaultItemKey) {
        if (icon != null && icon.hidden) {
            return;
        }
        String itemKey = icon != null && icon.itemKey != null ? icon.itemKey : defaultItemKey;
        ItemTemplate item = icon != null && icon.item != null ? icon.item : template.getItem(itemKey);

        ItemStack stack;
        if (item == null) {
            if (icon == null || icon.base == null) {
                return;
            }
            stack = icon.base.clone();
        } else {
            Placeholders values = icon == null || icon.placeholders.isEmpty()
                    ? placeholders
                    : Placeholders.empty().withAll(placeholders).withAll(icon.placeholders);
            UnaryOperator<String> text = raw -> text(raw, values);
            if (icon != null && icon.base != null) {
                stack = item.applyTo(icon.base, text);
            } else if (icon != null && icon.material != null) {
                stack = item.buildAs(icon.material, text);
            } else {
                stack = item.build(text);
            }
        }

        GuiItem guiItem = new GuiItem(stack, template.getActions(itemKey));
        if (icon != null) {
            icon.clicks.forEach(guiItem::addAction);
        }
        for (int slot : slots) {
            setItem(slot, guiItem);
        }
    }

    private String text(String raw, Placeholders values) {
        return values.apply(Utils.colorize(textProcessor.apply(raw)));
    }
}
