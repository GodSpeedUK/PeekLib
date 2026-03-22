package tech.aurasoftware.peeklib.message;

import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.chat.hover.content.Text;
import org.bukkit.entity.Player;
import tech.aurasoftware.peeklib.utils.Utils;

public class MessageBuilder {

    private final ComponentBuilder builder;
    private String currentHoverText;
    private ClickEvent currentClick;

    public MessageBuilder() {
        this.builder = new ComponentBuilder();
    }

    public MessageBuilder(String text) {
        this.builder = new ComponentBuilder(Utils.colorize(text));
    }

    public MessageBuilder text(String text) {
        TextComponent component = new TextComponent(TextComponent.fromLegacyText(Utils.colorize(text)));
        if (currentHoverText != null) {
            component.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new Text(Utils.colorize(currentHoverText))));
            currentHoverText = null;
        }
        if (currentClick != null) {
            component.setClickEvent(currentClick);
            currentClick = null;
        }
        builder.append(component);
        return this;
    }

    public MessageBuilder hover(String hoverText) {
        this.currentHoverText = hoverText;
        return this;
    }

    public MessageBuilder clickRunCommand(String command) {
        this.currentClick = new ClickEvent(ClickEvent.Action.RUN_COMMAND, command);
        return this;
    }

    public MessageBuilder clickSuggestCommand(String command) {
        this.currentClick = new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, command);
        return this;
    }

    public MessageBuilder clickOpenUrl(String url) {
        this.currentClick = new ClickEvent(ClickEvent.Action.OPEN_URL, url);
        return this;
    }

    public MessageBuilder clickCopy(String text) {
        this.currentClick = new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, text);
        return this;
    }

    public void send(Player player) {
        player.spigot().sendMessage(builder.create());
    }

    public void send(Iterable<? extends Player> players) {
        var components = builder.create();
        for (Player player : players) {
            player.spigot().sendMessage(components);
        }
    }
}
