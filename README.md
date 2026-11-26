# PeekLib

A Paper (Spigot-compatible) plugin framework for rapid Minecraft plugin development. Java 21, Maven.

## Features

- **Annotation-Based Commands** — Register commands via `@Command`, `@SubCommand`, `@Permission` annotations with automatic argument parsing and tab completion. No `plugin.yml` entries needed.
- **Database ORM** — TypeORM-style entity annotations (`@Entity`, `@Id`, `@Column`) with async `Repository<T>` supporting MySQL, PostgreSQL, SQLite, and MongoDB. All operations return `CompletableFuture`.
- **Configuration** — ConfigLib integration with custom serializers for `ItemStack` and `Location`. Simple `ConfigManager` for load/save/reload.
- **Config-Driven GUIs** — YAML-based GUI definitions with layout grids, item key mapping, and built-in click actions (command, close, open, message, sound). The same file can be drawn per player, with placeholders, paged lists and clicks bound in code.
- **Item Builder** — Fluent API for creating `ItemStack` instances with enchantments, lore, custom model data, skull textures, and more.
- **Scoreboard API** — Per-player scoreboards with flicker-free line updates.
- **Message Utilities** — JSON chat component builder with hover/click events, action bar, and title/subtitle utilities.
- **Event Utilities** — Functional event listener registration with lambda syntax and a per-key cooldown tracker.
- **Scheduler Wrapper** — Fluent `TaskBuilder` for sync/async delayed and repeating tasks.
- **Player Data Cache** — Per-player data lifecycle management with automatic join/quit loading and saving.

## Installation

Add the JitPack repository and PeekLib dependency to your `pom.xml`:

```xml
<repositories>
    <repository>
        <id>jitpack.io</id>
        <url>https://jitpack.io</url>
    </repository>
</repositories>
```

### As a Plugin Dependency

Install the PeekLib JAR on your server and add as a provided dependency:

```xml
<dependency>
    <groupId>com.github.GodSpeedUK</groupId>
    <artifactId>PeekLib</artifactId>
    <version>Tag</version>
    <scope>provided</scope>
</dependency>
```

Add `depend: [PeekLib]` to your `plugin.yml`.

### As a Compiled Library (No Server Install)

Shade PeekLib into your plugin JAR:

```xml
<dependency>
    <groupId>com.github.GodSpeedUK</groupId>
    <artifactId>PeekLib</artifactId>
    <version>Tag</version>
    <scope>compile</scope>
</dependency>
```

Use `maven-shade-plugin` to include it in your final JAR.

## Building

```bash
mvn clean install       # Install to local repo
mvn clean package       # Package with shaded dependencies
```

Requires Java 21.

---

## Quick Start

### Command System

```java
@Command(name = "economy", description = "Economy commands", aliases = {"eco"})
@Permission("myplugin.economy")
public class EconomyCommand {

    @DefaultCommand
    public void onDefault(Player sender) {
        sender.sendMessage("Use /economy give <player> <amount>");
    }

    @SubCommand(name = "give", description = "Give money to a player")
    @Permission("myplugin.economy.give")
    public void give(Player sender, Player target, double amount) {
        // target and amount are auto-parsed from command arguments
        sender.sendMessage("Gave " + amount + " to " + target.getName());
    }

    @TabComplete
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length == 1) return List.of("give", "take", "balance");
        return Collections.emptyList();
    }
}
```

Register in your plugin:

```java
CommandManager commandManager = new CommandManager(this);
commandManager.register(new EconomyCommand());
```

Built-in argument parsers: `String`, `int`/`Integer`, `double`/`Double`, `boolean`/`Boolean`, `Player`. Register custom parsers with `commandManager.registerParser(myParser)`. A parser can override `tabComplete(CommandSender sender, String partial)` to offer only what that sender may see.

### Database

Define an entity:

```java
@Entity(table = "players")
public class PlayerEntity {

    @Id
    @Column(name = "uuid")
    private String uuid;

    @Column(name = "balance")
    private double balance;

    @Column(name = "last_login")
    private long lastLogin;

    // No-args constructor required
    public PlayerEntity() {}

    // Getters and setters...
}
```

Connect and query:

```java
// MySQL
MySQLConnection connection = new MySQLConnection("localhost", 3306, "mydb", "user", "pass");
DatabaseManager db = new DatabaseManager(connection);
db.connect();

Repository<PlayerEntity> repo = db.getRepository(PlayerEntity.class);

// Save
PlayerEntity entity = new PlayerEntity();
entity.setUuid(player.getUniqueId().toString());
entity.setBalance(100.0);
repo.save(entity).thenAccept(saved -> {
    getLogger().info("Saved player data");
});

// Find
repo.findById(uuid).thenAccept(found -> {
    if (found != null) {
        getLogger().info("Balance: " + found.getBalance());
    }
});

// Query with criteria
repo.find(Criteria.eq("balance", 100.0).and(Criteria.gt("last_login", timestamp)))
    .thenAccept(results -> {
        results.forEach(e -> getLogger().info(e.getUuid()));
    });
```

**MongoDB** — use `MongoConnection` instead:

```java
MongoConnection connection = new MongoConnection("mongodb://localhost:27017", "mydb");
DatabaseManager db = new DatabaseManager(connection);
db.connect();
// Same Repository API as SQL
```

**SQLite** — use `SQLiteConnection` with a file path:

```java
SQLiteConnection connection = new SQLiteConnection(new File(getDataFolder(), "data.db"));
DatabaseManager db = new DatabaseManager(connection);
db.connect();
// Same Repository API as SQL — no server required
```

Tables/collections are auto-created. Missing columns are auto-added for SQL.

### Configuration

```java
@Configuration
public class MyConfig {
    public String serverName = "My Server";
    public int maxPlayers = 100;
    public List<String> motd = List.of("&aWelcome!", "&7Enjoy your stay");
}
```

```java
ConfigManager configManager = new ConfigManager(this);
MyConfig config = configManager.load(MyConfig.class, "config.yml");

// Access values
String name = config.serverName;

// Modify and save
config.maxPlayers = 200;
configManager.save(config);

// Reload from disk
config = configManager.reload(MyConfig.class);
```

Keys are the field names. For another style, pass a tweak; `save` and `reload` keep using it:

```java
import tech.aurasoftware.peeklib.lib.configlib.NameFormatters;

MyConfig config = configManager.load(MyConfig.class, "config.yml",
        b -> b.setNameFormatter(NameFormatters.LOWER_KEBAB_CASE));   // server-name, max-players
```

Custom serializers for `ItemStack` and `Location`:

```java
Map<String, Object> serialized = ItemStackSerializer.serialize(itemStack);
ItemStack deserialized = ItemStackSerializer.deserialize(serialized);

Map<String, Object> locData = LocationSerializer.serialize(location);
Location loc = LocationSerializer.deserialize(locData);
```

### GUI System

**From YAML config:**

```yaml
gui:
  title: "&6My Shop"
  rows: 3
  items:
    d:
      material: DIAMOND_SWORD
      name: "&cFlame Sword"
      lore:
        - "&7A legendary sword"
        - "&7Price: &a$500"
      enchantments:
        SHARPNESS: 5
        FIRE_ASPECT: 2
      actions:
        - type: command
          value: "buy sword %player%"
        - type: message
          value: "&aYou purchased a Flame Sword!"
        - type: sound
          value: ENTITY_PLAYER_LEVELUP   # or the key: entity.player.levelup
    g:
      material: LIME_STAINED_GLASS_PANE
      name: " "
    x:
      material: BARRIER
      name: "&cClose"
      actions:
        - type: close
  layout:
    - "gggdggggg"
    - "ggggggggg"
    - "ggggxgggg"
```

```java
GuiManager guiManager = new GuiManager(this);
ConfigurationSection section = getConfig().getConfigurationSection("gui");
Gui shopGui = guiManager.loadFromConfig("shop", section);

// Open for a player
shopGui.open(player);
```

Item keys: `material`, `amount`, `name`, `lore`, `customModelData`, `enchantments`, `flags`, `unbreakable`, `glow`, `actions`.

**Per-player GUIs from the same file:**

A GUI loaded with `loadFromConfig` is the same for everyone. For a menu that shows a player's own data, load the file as a template and say in code what the config cannot know. The file keeps deciding where things are and what they look like.

```yaml
title: "&8Friends of %player%"
rows: 3
items:
  i:
    material: BOOK
    name: "&dFriends &7(%count%)"
  f:                       # one friend per f in the layout
    material: PLAYER_HEAD
    name: "&d%name%"
    lore: ["&fStatus: %status%"]
  p:
    material: ARROW
    name: "&7Page %page%/%pages%"
  n:
    material: ARROW
    name: "&7Page %page%/%pages%"
  empty:                   # a longer key is a named look, not placed by the layout
    material: GRAY_DYE
    name: "&cNo friends yet"
layout:
  - "    i    "
  - " fffffff "
  - "p       n"
```

```java
GuiTemplate template = guiManager.loadTemplate(section);

template.create(gui -> {
    gui.placeholder("player", player.getName()).placeholder("count", friends.size());
    gui.list('f', friends, (friend, icon) -> icon
            .base(headOf(friend))                         // style a prepared stack
            .placeholder("name", friend.name())
            .placeholder("status", friend.isOnline() ? "Online" : "Offline")
            .onClick((clicker, event) -> {
                remove(friend);
                gui.refresh();                            // redraw in place
            }));
    gui.whenEmpty('f', "empty");                          // shown in the middle f slot
    gui.pager('f', 'p', 'n');                             // arrows appear when there is a page to go to
}).onClose(closer -> save(closer)).open(player);
```

The renderer runs on every `open` and `refresh`. Other things it can do with a layout character: `gui.icon('s').item("locked")` (show a named look), `.material(Material.DIAMOND)`, `.hide()`, `.onClick(...)`. Text is colourised first and placeholders are filled in after, so a value is shown exactly as given.

**GUI files from a config class:**

`GuiConfig` is the same file as a ConfigLib class, for plugins that keep their defaults in code. Extend it to keep a menu's own settings in the same file.

```java
@Configuration
public class FriendsGui extends GuiConfig {
    public String online = "&bOnline";

    public FriendsGui() {
        super("&8Friends", 3);
        item("f", new GuiItemConfig("PLAYER_HEAD", "&d%name%", "&fStatus: %status%"));
        item("b", new GuiItemConfig("ARROW", "&bBack").action("command", "menu"));
        layout("         ", " fffffff ", "b        ");
    }
}

FriendsGui config = configManager.load(FriendsGui.class, "guis/friends.yml");
GuiTemplate template = config.toTemplate(guiManager);
```

**Programmatic GUI creation:**

```java
Gui gui = new Gui("&6My GUI", 3);
gui.setItem(13, new GuiItem(
    new ItemBuilder(Material.DIAMOND).name("&bClick Me").build()
).addAction(new MessageAction("&aYou clicked the diamond!")));
gui.open(player);
```

While a GUI is open, `setItem`, `removeItem` and `clear` show at once. `gui.onClose(player -> ...)` runs when a player stops looking at it, and `gui.onRender(g -> ...)` with `gui.refresh()` redraws it from code. Any number of `GuiManager`s share one click listener.

**Available actions:** `CommandAction`, `CloseAction`, `OpenGuiAction`, `MessageAction`, `SoundAction`

### Item Builder

```java
ItemStack item = new ItemBuilder(Material.DIAMOND_SWORD)
    .name("&cLegendary Sword")
    .lore("&7A powerful weapon", "&7Damage: &c+50")
    .enchant(Enchantment.SHARPNESS, 5)
    .enchant(Enchantment.FIRE_ASPECT, 2)
    .flags(ItemFlag.HIDE_ENCHANTS)
    .unbreakable(true)
    .customModelData(1001)
    .build();

// Glowing item (glint override on 1.20.5+, a hidden enchant before that)
ItemStack glow = new ItemBuilder(Material.DIAMOND)
    .name("&eSpecial Item")
    .glow()
    .build();

// Player skull
ItemStack skull = new ItemBuilder(Material.PLAYER_HEAD)
    .skullOwner("Notch")
    .name("&6Notch's Head")
    .build();
```

### Scoreboard

Sidebars use Paper's Adventure API, so PeekLib needs Paper (or a fork) from 1.20.4. Text may mix
MiniMessage tags (`<gradient:gold:yellow>`, `<rainbow>`), legacy `&` codes and `#RRGGBB` hex
colours; see `Text.parse`.

```java
ScoreboardManager scoreboardManager = new ScoreboardManager(this);

PeekScoreboard sb = scoreboardManager.create(player, "<gradient:gold:yellow>My Server</gradient>");
sb.setNumbersHidden(true); // hide the red score numbers
sb.setLines(List.of(
    "&7Welcome, &f" + player.getName(),
    "",
    "&7Balance: &a$1,000",
    "&7Rank: &eVIP"
));

// Only rows whose text changed are rewritten, so calling setLines every tick is cheap and
// does not flicker. A different number of rows adds or drops rows at the bottom.
sb.setLines(newLines);

// Rewrite one existing row (it cannot add or drop rows)
sb.setLine(2, "&7Balance: &a$2,000");

scoreboardManager.remove(player);
```

At most 15 rows are drawn (`PeekScoreboard.MAX_LINES`).

**Animated text.** `AnimatedText` is a config class: fixed `text`, or `frames` that cycle every
`interval` ticks. You own the tick counter, so every player sees the same frame.

```java
@Configuration
public class MyConfig {
    public AnimatedText title = AnimatedText.of(10, "<gold>Server", "<yellow>Server");
}
// each update: sb.setTitle(config.title.at(tick));
```

### Message Utilities

```java
// JSON chat component with hover and click
new MessageBuilder()
    .hover("&aClick to teleport!")
    .clickRunCommand("/spawn")
    .text("&6[Click to Spawn]")
    .text(" &7or ")
    .hover("&7Opens the wiki")
    .clickOpenUrl("https://wiki.example.com")
    .text("&b[Wiki]")
    .send(player);

// Action bar
ActionBar.send(player, "&aYou found a &6Diamond&a!");

// Title
Title.send(player, "&6Welcome!", "&7to My Server", 10, 70, 20);
```

### Event Utilities

```java
// Functional event listener
Events.listen(this, PlayerJoinEvent.class, event -> {
    event.getPlayer().sendMessage("Welcome!");
});

// With priority
Events.listen(this, BlockBreakEvent.class, EventPriority.HIGH, event -> {
    // Handle block break
});

// Cooldown tracker
Cooldown attackCooldown = Cooldown.ofSeconds(3);

// In your listener
if (attackCooldown.isOnCooldown(player.getName())) {
    Duration remaining = attackCooldown.getRemaining(player.getName());
    player.sendMessage("Wait " + remaining.getSeconds() + "s!");
    return;
}
attackCooldown.set(player.getName());

// Act at the moment a cooldown ends
TaskBuilder.of(this).sync().repeat(20L).run(() -> {
    for (String key : attackCooldown.sweepExpired()) {
        // key's cooldown ran out since the last sweep
    }
});
```

### Scheduler

```java
// Async delayed task
TaskBuilder.of(this).async().delay(20L).run(() -> {
    // Runs async after 1 second (20 ticks)
});

// Sync repeating task
TaskBuilder.of(this).sync().delay(0).repeat(100L).run(() -> {
    // Runs every 5 seconds on the main thread
});

// Simple immediate async task
TaskBuilder.of(this).async().run(() -> {
    // Runs immediately on async thread
});
```

### Player Data Cache

```java
public class MyPlayerData extends PlayerData {
    private int coins;

    public MyPlayerData(UUID uuid) {
        super(uuid);
    }

    public int getCoins() { return coins; }
    public void setCoins(int coins) { this.coins = coins; }
}
```

```java
Repository<PlayerEntity> repo = db.getRepository(PlayerEntity.class);

PlayerDataManager<MyPlayerData> dataManager = new PlayerDataManager<>(this, new PlayerDataProvider<>() {
    @Override
    public CompletableFuture<MyPlayerData> load(UUID uuid) {
        return repo.findById(uuid.toString()).thenApply(entity -> {
            MyPlayerData data = new MyPlayerData(uuid);
            if (entity != null) data.setCoins((int) entity.getBalance());
            return data;
        });
    }

    @Override
    public CompletableFuture<Void> save(MyPlayerData data) {
        PlayerEntity entity = new PlayerEntity();
        entity.setUuid(data.getUuid().toString());
        entity.setBalance(data.getCoins());
        return repo.save(entity).thenApply(e -> null);
    }

    @Override
    public MyPlayerData create(UUID uuid) {
        return new MyPlayerData(uuid);
    }
});

// Access cached data anywhere
MyPlayerData data = dataManager.get(player);
data.setCoins(data.getCoins() + 100);
```

Data is automatically loaded on join and saved on quit.

---

## Changes in 1.2.0

- **GUIs per player.** `GuiTemplate` / `TemplateGui`: placeholders in the title, names and lore, paged lists, page arrows, named looks, and clicks bound to a layout character in code.
- **`Gui`.** Changes show in an open GUI at once; `refresh()`, `onRender`, `onClose`, `removeItem`, `clear`, `isViewing`. Rows are kept between 1 and 6.
- **One click listener.** Creating a second `GuiManager` no longer makes every click run twice.
- **`GuiConfig`, `GuiItemConfig`, `GuiActionConfig`.** The GUI file as a ConfigLib class.
- **`ItemTemplate`** and **`Placeholders`.** An item as written in config, built with placeholders.
- **`ConfigManager.load(..., tweak)`.** Custom ConfigLib settings such as kebab-case keys, kept by `save` and `reload`. `save` used to ignore them.
- **Item keys.** `glow: true` is new; `custom-model-data` is read as well as `customModelData`.
- **Sounds.** A `sound` action takes the sound's key or its constant name, and no longer depends on `Sound` being an enum. `new SoundAction(String key, volume, pitch)` plays resource-pack sounds.
- **`ItemBuilder.glow()`** no longer uses `Enchantment.LUCK`, which newer servers do not have.
- **Layouts.** A row shorter than nine characters no longer shifts the rows below it.
- **`Cooldown.sweepExpired()`.** The keys whose cooldown ran out since the last call.
- **`ArgumentParser.tabComplete(CommandSender, String)`.** Completions that depend on who is typing. `tabComplete(String)` is now optional.

Everything in 1.1.0 is still there and behaves the same, with these exceptions: `glow()` adds no enchantment on 1.20.5+, an item with an empty `name` keeps its vanilla name, and `ItemStackSerializer.deserialize` reads a missing `material` as `STONE`.

---

## License

MIT
