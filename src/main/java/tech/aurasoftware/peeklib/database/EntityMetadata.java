package tech.aurasoftware.peeklib.database;

import tech.aurasoftware.peeklib.database.annotation.*;

import java.lang.reflect.Field;
import java.util.*;

public class EntityMetadata<T> {

    private final Class<T> entityClass;
    private final String tableName;
    private final List<FieldMapping> fields;
    private final FieldMapping idField;

    private EntityMetadata(Class<T> entityClass, String tableName, List<FieldMapping> fields, FieldMapping idField) {
        this.entityClass = entityClass;
        this.tableName = tableName;
        this.fields = fields;
        this.idField = idField;
    }

    public static <T> EntityMetadata<T> of(Class<T> entityClass) {
        Entity entity = entityClass.getAnnotation(Entity.class);
        if (entity == null) {
            throw new IllegalArgumentException(entityClass.getName() + " is not annotated with @Entity");
        }

        String tableName = entity.table();
        List<FieldMapping> fieldMappings = new ArrayList<>();
        FieldMapping idFieldMapping = null;

        for (Field field : getAllFields(entityClass)) {
            if (field.isAnnotationPresent(Transient.class)) {
                continue;
            }

            field.setAccessible(true);

            Column column = field.getAnnotation(Column.class);
            String columnName = (column != null && !column.name().isEmpty()) ? column.name() : field.getName();

            boolean isId = field.isAnnotationPresent(Id.class);
            boolean isAutoIncrement = field.isAnnotationPresent(AutoIncrement.class);

            FieldMapping mapping = new FieldMapping(field, columnName, isId, isAutoIncrement);
            fieldMappings.add(mapping);

            if (isId) {
                idFieldMapping = mapping;
            }
        }

        if (idFieldMapping == null) {
            throw new IllegalArgumentException(entityClass.getName() + " has no field annotated with @Id");
        }

        return new EntityMetadata<>(entityClass, tableName, Collections.unmodifiableList(fieldMappings), idFieldMapping);
    }

    private static List<Field> getAllFields(Class<?> clazz) {
        List<Field> fields = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        Class<?> current = clazz;
        while (current != null && current != Object.class) {
            for (Field field : current.getDeclaredFields()) {
                if (seen.add(field.getName())) {
                    fields.add(field);
                }
            }
            current = current.getSuperclass();
        }
        return fields;
    }

    public Class<T> getEntityClass() {
        return entityClass;
    }

    public String getTableName() {
        return tableName;
    }

    public List<FieldMapping> getFields() {
        return fields;
    }

    public FieldMapping getIdField() {
        return idField;
    }

    public Object getIdValue(T entity) {
        try {
            return idField.field().get(entity);
        } catch (IllegalAccessException e) {
            throw new RuntimeException("Failed to read ID field from entity", e);
        }
    }

    public void setIdValue(T entity, Object value) {
        try {
            idField.field().set(entity, value);
        } catch (IllegalAccessException e) {
            throw new RuntimeException("Failed to set ID field on entity", e);
        }
    }

    public Map<String, Object> toMap(T entity) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (FieldMapping fm : fields) {
            try {
                map.put(fm.columnName(), fm.field().get(entity));
            } catch (IllegalAccessException e) {
                throw new RuntimeException("Failed to read field: " + fm.field().getName(), e);
            }
        }
        return map;
    }

    public T fromMap(Map<String, Object> map) {
        try {
            var constructor = entityClass.getDeclaredConstructor();
            constructor.setAccessible(true);
            T instance = constructor.newInstance();
            for (FieldMapping fm : fields) {
                Object value = map.get(fm.columnName());
                if (value != null) {
                    fm.field().set(instance, convertValue(value, fm.field().getType()));
                }
            }
            return instance;
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Failed to instantiate entity: " + entityClass.getName(), e);
        }
    }

    private Object convertValue(Object value, Class<?> targetType) {
        if (value == null) return null;
        if (targetType.isAssignableFrom(value.getClass())) return value;

        // Handle common type conversions from JDBC/BSON
        if (targetType == int.class || targetType == Integer.class) {
            return ((Number) value).intValue();
        } else if (targetType == long.class || targetType == Long.class) {
            return ((Number) value).longValue();
        } else if (targetType == double.class || targetType == Double.class) {
            return ((Number) value).doubleValue();
        } else if (targetType == float.class || targetType == Float.class) {
            return ((Number) value).floatValue();
        } else if (targetType == boolean.class || targetType == Boolean.class) {
            if (value instanceof Number num) return num.intValue() != 0;
            return Boolean.parseBoolean(value.toString());
        } else if (targetType == String.class) {
            return value.toString();
        } else if (targetType == java.util.UUID.class && value instanceof String s) {
            return java.util.UUID.fromString(s);
        }

        return value;
    }

    public record FieldMapping(Field field, String columnName, boolean isId, boolean isAutoIncrement) {
    }
}
