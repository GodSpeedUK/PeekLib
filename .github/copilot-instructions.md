# Project Guidelines

## Overview

PeekLib is a Spigot/Bukkit Minecraft plugin framework (Java 21, Maven) for rapid plugin development. It provides annotation-based commands, TypeORM-style database ORM, ConfigLib configuration, config-driven GUIs, and utility modules. Supports dual usage: as a server plugin dependency or as a shaded compile-time library.

The main entry point is `PeekLib` extending `JavaPlugin`. Managers are initialized in `onEnable()` and exposed via `PeekLib.getInstance()`.

## Code Style

- Java 21 — use modern language features (records, sealed classes, pattern matching) where appropriate
- Package root: `tech.aurasoftware.peeklib`
- Follow standard Java naming conventions (PascalCase classes, camelCase methods/fields)
- Utility classes go in the `utils` package

## Architecture

- Paper API 1.20.4 (`provided` scope — do not shade it; sidebars use Adventure/MiniMessage and number formats)
- All other dependencies (ConfigLib, HikariCP, MongoDB driver, Gson) are `compile` scope and shaded/relocated via `maven-shade-plugin`
- Plugin metadata lives in `src/main/resources/plugin.yml`
- Keep the main plugin class thin; delegate logic to dedicated managers/services

### Package Structure

- `command/` — Annotation-based command system (`@Command`, `@SubCommand`, `@Permission`), argument parsers, `CommandManager`
- `database/` — Entity annotations (`@Entity`, `@Id`, `@Column`), connection layer (MySQL/Postgres/SQLite/MongoDB), `Repository<T>` with `CompletableFuture` async operations, `DatabaseManager`
- `config/` — `ConfigManager` wrapping ConfigLib, custom serializers for `ItemStack` and `Location`
- `gui/` — Config-driven GUI system with layout parsing, action system (command, close, open, message, sound), `GuiManager`
- `item/` — Fluent `ItemBuilder`
- `scoreboard/` — Per-player `PeekScoreboard` with flicker-free updates, `ScoreboardManager`
- `message/` — `MessageBuilder` (JSON chat components), `ActionBar`, `Title`
- `event/` — Functional `Events.listen()`, `Cooldown` tracker
- `scheduler/` — Fluent `TaskBuilder` wrapping BukkitScheduler
- `player/` — `PlayerData` base class, `PlayerDataProvider`, `PlayerDataManager` with join/quit lifecycle
- `utils/` — General utilities (`Utils.colorize()`)

## Build and Test

- Build: `mvn clean install`
- Package with shading: `mvn clean package`
- Java 21 required (`maven.compiler.source` / `target` = 21)

## Conventions

- Use Bukkit/Spigot APIs for scheduling, events, and commands — avoid raw threads
- Color formatting uses `Utils.colorize()` which supports hex colors (`#RRGGBB`) and `&` color codes

## Logging
- Use `getLogger()` for plugin logging
- Log important lifecycle events (enable/disable) and errors
- Avoid excessive debug logging in production code; use `getLogger().fine()` for verbose output that can be enabled with a debug flag.

## Programming Practices
- Use dependency injection where possible (e.g., pass dependencies via constructors)
- Favor immutability and thread safety in shared data structures
- Handle exceptions gracefully and log errors with stack traces for debugging
- Write clean, readable code with meaningful variable/method names and comments where necessary
- Follow SOLID principles and design patterns to keep code maintainable and extensible
- Ensure reusability of classes and methods to avoid code duplication, especially in utility functions and common operations. Always consider how a piece of code can be reused in different contexts before implementing it. Always scan for opportunities to refactor code into reusable methods or classes, and avoid writing code that is specific to a single use case when it can be generalized.
