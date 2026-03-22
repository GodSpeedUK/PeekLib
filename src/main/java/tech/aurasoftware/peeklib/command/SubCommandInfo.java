package tech.aurasoftware.peeklib.command;

import tech.aurasoftware.peeklib.command.annotation.Permission;
import tech.aurasoftware.peeklib.command.annotation.SubCommand;

import java.lang.reflect.Method;
import java.util.List;

public record SubCommandInfo(
        String name,
        String description,
        String usage,
        Method method,
        String permission,
        String permissionMessage,
        List<Class<?>> parameterTypes
) {

    public static SubCommandInfo from(Method method, SubCommand annotation) {
        Permission perm = method.getAnnotation(Permission.class);
        List<Class<?>> params = List.of(method.getParameterTypes());

        return new SubCommandInfo(
                annotation.name(),
                annotation.description(),
                annotation.usage(),
                method,
                perm != null ? perm.value() : null,
                perm != null ? perm.message() : null,
                params
        );
    }
}
