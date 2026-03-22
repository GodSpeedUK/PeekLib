# PeekLib

A Spigot/Bukkit plugin framework for rapid Minecraft plugin development. Java 21, Maven.

## Features

- **Annotation-Based Commands** — Register commands via `@Command`, `@SubCommand`, `@Permission` annotations with automatic argument parsing and tab completion. No `plugin.yml` entries needed.
- **Database ORM** — TypeORM-style entity annotations (`@Entity`, `@Id`, `@Column`) with async `Repository<T>` supporting MySQL, PostgreSQL, SQLite, and MongoDB. All operations return `CompletableFuture`.
- **Configuration** — ConfigLib integration with custom serializers for `ItemStack` and `Location`. Simple `ConfigManager` for load/save/reload.
- **Config-Driven GUIs** — YAML-based GUI definitions with layout grids, item key mapping, and built-in click actions (command, close, open, message, sound).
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

Built-in argument parsers: `String`, `int`/`Integer`, `double`/`Double`, `boolean`/`Boolean`, `Player`. Register custom parsers with `commandManager.registerParser(myParser)`.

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
          value: ENTITY_PLAYER_LEVELUP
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

**Programmatic GUI creation:**

```java
Gui gui = new Gui("&6My GUI", 3);
gui.setItem(13, new GuiItem(
    new ItemBuilder(Material.DIAMOND).name("&bClick Me").build()
).addAction(new MessageAction("&aYou clicked the diamond!")));
gui.open(player);
```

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

// Glowing item (hidden enchant)
ItemStack glow = new ItemBuilder(Material.NETHER_STAR)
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

```java
ScoreboardManager scoreboardManager = new ScoreboardManager(this);

PeekScoreboard sb = scoreboardManager.create(player, "&6My Server");
sb.setLines(List.of(
    "&7Welcome, &f" + player.getName(),
    "",
    "&7Balance: &a$1,000",
    "&7Rank: &eVIP",
    "",
    "&7play.myserver.com"
));

// Update a single line without flicker
sb.setLine(2, "&7Balance: &a$2,000");

// Remove
scoreboardManager.remove(player);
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

## License

MIT
