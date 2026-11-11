package tech.aurasoftware.peeklib.command;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandMap;
import org.bukkit.command.CommandSender;
import org.bukkit.command.defaults.BukkitCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import tech.aurasoftware.peeklib.command.argument.*;
import tech.aurasoftware.peeklib.utils.Utils;

import java.lang.reflect.Method;
import java.util.*;
import java.util.logging.Level;

public class CommandManager {

    private final JavaPlugin plugin;
    private final Map<String, CommandInfo> commands = new HashMap<>();
    private final Map<Class<?>, ArgumentParser<?>> parsers = new HashMap<>();
    private CommandMap commandMap;

    public CommandManager(JavaPlugin plugin) {
        this.plugin = plugin;
        registerDefaultParsers();
        resolveCommandMap();
    }

    private void registerDefaultParsers() {
        registerParser(new StringParser());
        registerParser(new IntParser());
        registerParser(new DoubleParser());
        registerParser(new BooleanParser());
        registerParser(new PlayerParser());
    }

    private void resolveCommandMap() {
        try {
            var field = Bukkit.getServer().getClass().getDeclaredField("commandMap");
            field.setAccessible(true);
            commandMap = (CommandMap) field.get(Bukkit.getServer());
        } catch (ReflectiveOperationException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to access CommandMap via reflection", e);
        }
    }

    public void registerParser(ArgumentParser<?> parser) {
        parsers.put(parser.getType(), parser);
        // Also map primitive types
        if (parser.getType() == Integer.class) {
            parsers.put(int.class, parser);
        } else if (parser.getType() == Double.class) {
            parsers.put(double.class, parser);
        } else if (parser.getType() == Boolean.class) {
            parsers.put(boolean.class, parser);
        }
    }

    public void register(Object commandInstance) {
        CommandInfo info = CommandInfo.from(commandInstance);
        commands.put(info.name(), info);

        if (commandMap == null) {
            plugin.getLogger().severe("CommandMap is not available — cannot register command: " + info.name());
            return;
        }

        BukkitCommand bukkitCommand = new BukkitCommand(info.name(), info.description(), info.usage(), info.aliases()) {
            @Override
            public boolean execute(CommandSender sender, String label, String[] args) {
                return handleExecution(info, sender, args);
            }

            @Override
            public List<String> tabComplete(CommandSender sender, String alias, String[] args) {
                return handleTabComplete(info, sender, args);
            }
        };

        if (info.permission() != null) {
            bukkitCommand.setPermission(info.permission());
        }

        commandMap.register(plugin.getName().toLowerCase(), bukkitCommand);
        plugin.getLogger().info("Registered command: /" + info.name());
    }

    private boolean handleExecution(CommandInfo info, CommandSender sender, String[] args) {
        // Check base permission
        if (info.permission() != null && !sender.hasPermission(info.permission())) {
            sender.sendMessage(Utils.colorize(info.permissionMessage()));
            return true;
        }

        // Route to subcommand if args provided
        if (args.length > 0) {
            String subName = args[0].toLowerCase();
            SubCommandInfo sub = info.subCommands().get(subName);
            if (sub != null) {
                return executeSubCommand(info, sub, sender, Arrays.copyOfRange(args, 1, args.length));
            }
        }

        // Try default command method
        if (info.defaultMethod() != null) {
            return invokeMethod(info.instance(), info.defaultMethod(), sender, args);
        }

        // No subcommand matched and no default — show usage/help
        sendHelp(info, sender);
        return true;
    }

    private boolean executeSubCommand(CommandInfo info, SubCommandInfo sub, CommandSender sender, String[] args) {
        // Check subcommand permission
        if (sub.permission() != null && !sender.hasPermission(sub.permission())) {
            sender.sendMessage(Utils.colorize(sub.permissionMessage()));
            return true;
        }

        return invokeMethod(info.instance(), sub.method(), sender, args);
    }

    private boolean invokeMethod(Object instance, Method method, CommandSender sender, String[] args) {
        Class<?>[] paramTypes = method.getParameterTypes();
        Object[] parsedArgs = new Object[paramTypes.length];

        // First param is always the sender
        if (paramTypes.length == 0) {
            plugin.getLogger().warning("Command method " + method.getName() + " has no parameters — first parameter must be CommandSender or Player.");
            return true;
        }

        // Validate sender type
        if (Player.class.isAssignableFrom(paramTypes[0])) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(Utils.colorize("&cThis command can only be executed by a player."));
                return true;
            }
            parsedArgs[0] = player;
        } else {
            parsedArgs[0] = sender;
        }

        // Parse remaining arguments
        int argIndex = 0;
        for (int i = 1; i < paramTypes.length; i++) {
            Class<?> type = paramTypes[i];

            // Special case: String[] captures all remaining args
            if (type == String[].class) {
                parsedArgs[i] = argIndex < args.length
                        ? Arrays.copyOfRange(args, argIndex, args.length)
                        : new String[0];
                argIndex = args.length;
                continue;
            }

            if (argIndex >= args.length) {
                sender.sendMessage(Utils.colorize("&cNot enough arguments. Usage: " + method.getName()));
                return true;
            }

            ArgumentParser<?> parser = parsers.get(type);
            if (parser == null) {
                plugin.getLogger().warning("No argument parser registered for type: " + type.getName());
                sender.sendMessage(Utils.colorize("&cInternal error: unsupported argument type."));
                return true;
            }

            try {
                parsedArgs[i] = parser.parse(args[argIndex]);
            } catch (ArgumentParseException e) {
                sender.sendMessage(Utils.colorize("&c" + e.getMessage()));
                return true;
            }
            argIndex++;
        }

        try {
            method.invoke(instance, parsedArgs);
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Error executing command method: " + method.getName(), e);
            sender.sendMessage(Utils.colorize("&cAn internal error occurred while executing this command."));
        }
        return true;
    }

    private List<String> handleTabComplete(CommandInfo info, CommandSender sender, String[] args) {
        // Check base permission for tab complete
        if (info.permission() != null && !sender.hasPermission(info.permission())) {
            return Collections.emptyList();
        }

        // Try custom tab complete method first
        if (info.tabCompleteMethod() != null) {
            try {
                @SuppressWarnings("unchecked")
                List<String> result = (List<String>) info.tabCompleteMethod().invoke(info.instance(), sender, args);
                if (result != null) {
                    return result;
                }
            } catch (Exception e) {
                plugin.getLogger().log(Level.WARNING, "Error in tab complete method", e);
            }
        }

        // Auto tab complete
        if (args.length == 1) {
            // Complete subcommand names
            String partial = args[0].toLowerCase();
            List<String> completions = new ArrayList<>();
            for (Map.Entry<String, SubCommandInfo> entry : info.subCommands().entrySet()) {
                SubCommandInfo sub = entry.getValue();
                if (sub.permission() != null && !sender.hasPermission(sub.permission())) {
                    continue;
                }
                if (entry.getKey().startsWith(partial)) {
                    completions.add(entry.getKey());
                }
            }
            return completions;
        }

        // Complete subcommand arguments
        if (args.length > 1) {
            String subName = args[0].toLowerCase();
            SubCommandInfo sub = info.subCommands().get(subName);
            if (sub != null) {
                return getSubCommandTabCompletions(sub, sender, args);
            }
        }

        return Collections.emptyList();
    }

    private List<String> getSubCommandTabCompletions(SubCommandInfo sub, CommandSender sender, String[] args) {
        // args[0] = subcommand name, args[1..] = subcommand args
        // paramTypes[0] = sender, paramTypes[1..] = arguments
        List<Class<?>> paramTypes = sub.parameterTypes();
        int paramIndex = args.length - 1; // which parameter we're completing (1-indexed from subcommand args)

        if (paramIndex < paramTypes.size()) {
            Class<?> type = paramTypes.get(paramIndex);
            ArgumentParser<?> parser = parsers.get(type);
            if (parser != null) {
                return parser.tabComplete(sender, args[args.length - 1]);
            }
        }

        return Collections.emptyList();
    }

    private void sendHelp(CommandInfo info, CommandSender sender) {
        sender.sendMessage(Utils.colorize("&6/" + info.name() + " &7- " + info.description()));
        if (!info.usage().isEmpty()) {
            sender.sendMessage(Utils.colorize("&7Usage: &f" + info.usage()));
        }
        for (SubCommandInfo sub : info.subCommands().values()) {
            if (sub.permission() != null && !sender.hasPermission(sub.permission())) {
                continue;
            }
            String line = "&6/" + info.name() + " " + sub.name() + " &7- " + sub.description();
            sender.sendMessage(Utils.colorize(line));
        }
    }

    public Map<String, CommandInfo> getCommands() {
        return Collections.unmodifiableMap(commands);
    }
}
