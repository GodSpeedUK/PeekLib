package tech.aurasoftware.peeklib.command;

import tech.aurasoftware.peeklib.command.annotation.Command;
import tech.aurasoftware.peeklib.command.annotation.DefaultCommand;
import tech.aurasoftware.peeklib.command.annotation.Permission;
import tech.aurasoftware.peeklib.command.annotation.SubCommand;
import tech.aurasoftware.peeklib.command.annotation.TabComplete;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public record CommandInfo(
        String name,
        String description,
        String usage,
        List<String> aliases,
        String permission,
        String permissionMessage,
        Object instance,
        Method defaultMethod,
        Method tabCompleteMethod,
        Map<String, SubCommandInfo> subCommands
) {

    public static CommandInfo from(Object commandInstance) {
        Class<?> clazz = commandInstance.getClass();
        Command annotation = clazz.getAnnotation(Command.class);
        if (annotation == null) {
            throw new IllegalArgumentException(clazz.getName() + " is not annotated with @Command");
        }

        Permission perm = clazz.getAnnotation(Permission.class);
        Map<String, SubCommandInfo> subCommands = new HashMap<>();
        Method defaultMethod = null;
        Method tabCompleteMethod = null;

        for (Method method : clazz.getDeclaredMethods()) {
            method.setAccessible(true);

            if (method.isAnnotationPresent(SubCommand.class)) {
                SubCommand sub = method.getAnnotation(SubCommand.class);
                subCommands.put(sub.name().toLowerCase(), SubCommandInfo.from(method, sub));
            }

            if (method.isAnnotationPresent(DefaultCommand.class)) {
                defaultMethod = method;
            }

            if (method.isAnnotationPresent(TabComplete.class)) {
                tabCompleteMethod = method;
            }
        }

        return new CommandInfo(
                annotation.name().toLowerCase(),
                annotation.description(),
                annotation.usage(),
                List.of(annotation.aliases()),
                perm != null ? perm.value() : null,
                perm != null ? perm.message() : null,
                commandInstance,
                defaultMethod,
                tabCompleteMethod,
                subCommands
        );
    }
}
