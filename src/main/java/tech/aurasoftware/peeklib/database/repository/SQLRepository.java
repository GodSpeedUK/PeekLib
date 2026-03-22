package tech.aurasoftware.peeklib.database.repository;

import tech.aurasoftware.peeklib.database.EntityMetadata;
import tech.aurasoftware.peeklib.database.EntityMetadata.FieldMapping;
import tech.aurasoftware.peeklib.database.connection.SQLConnection;
import tech.aurasoftware.peeklib.database.query.Criteria;
import tech.aurasoftware.peeklib.database.query.Criteria.CriteriaEntry;
import tech.aurasoftware.peeklib.database.query.Criteria.LogicalGroup;
import tech.aurasoftware.peeklib.database.query.SortOrder;

import java.sql.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public class SQLRepository<T> implements Repository<T> {

    private final SQLConnection connection;
    private final EntityMetadata<T> metadata;
    private boolean tableCreated = false;

    public SQLRepository(SQLConnection connection, EntityMetadata<T> metadata) {
        this.connection = connection;
        this.metadata = metadata;
    }

    private void ensureTable() {
        if (tableCreated) return;
        try (Connection conn = connection.getConnection();
             Statement stmt = conn.createStatement()) {

            StringBuilder sql = new StringBuilder("CREATE TABLE IF NOT EXISTS ");
            sql.append(metadata.getTableName()).append(" (");

            List<String> columns = new ArrayList<>();
            for (FieldMapping fm : metadata.getFields()) {
                StringBuilder col = new StringBuilder(fm.columnName()).append(" ").append(getSqlType(fm));
                if (fm.isId()) {
                    col.append(" PRIMARY KEY");
                }
                if (fm.isAutoIncrement()) {
                    col.append(" ").append(connection.getAutoIncrementKeyword());
                }
                columns.add(col.toString());
            }
            sql.append(String.join(", ", columns));
            sql.append(")");

            stmt.executeUpdate(sql.toString());

            // Check for missing columns and add them
            syncColumns(conn);

            tableCreated = true;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to create/sync table: " + metadata.getTableName(), e);
        }
    }

    private void syncColumns(Connection conn) throws SQLException {
        Set<String> existingColumns = new HashSet<>();
        DatabaseMetaData dbMeta = conn.getMetaData();
        try (ResultSet rs = dbMeta.getColumns(null, null, metadata.getTableName(), null)) {
            while (rs.next()) {
                existingColumns.add(rs.getString("COLUMN_NAME").toLowerCase());
            }
        }

        for (FieldMapping fm : metadata.getFields()) {
            if (!existingColumns.contains(fm.columnName().toLowerCase())) {
                String alterSql = "ALTER TABLE " + metadata.getTableName() + " ADD COLUMN " + fm.columnName() + " " + getSqlType(fm);
                try (Statement stmt = conn.createStatement()) {
                    stmt.executeUpdate(alterSql);
                }
            }
        }
    }

    private String getSqlType(FieldMapping fm) {
        Class<?> type = fm.field().getType();
        if (type == int.class || type == Integer.class) return "INT";
        if (type == long.class || type == Long.class) return "BIGINT";
        if (type == float.class || type == Float.class) return "FLOAT";
        if (type == double.class || type == Double.class) return "DOUBLE";
        if (type == boolean.class || type == Boolean.class) return "BOOLEAN";
        if (type == String.class) return fm.isId() ? "VARCHAR(255)" : "TEXT";
        if (type == java.util.UUID.class) return "VARCHAR(36)";
        return "TEXT";
    }

    @Override
    public CompletableFuture<T> findById(Object id) {
        return CompletableFuture.supplyAsync(() -> {
            ensureTable();
            String sql = "SELECT * FROM " + metadata.getTableName() + " WHERE " + metadata.getIdField().columnName() + " = ?";
            try (Connection conn = connection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                setParameter(ps, 1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return mapRow(rs);
                    }
                    return null;
                }
            } catch (SQLException e) {
                throw new RuntimeException("Failed to find by ID", e);
            }
        });
    }

    @Override
    public CompletableFuture<List<T>> findAll() {
        return CompletableFuture.supplyAsync(() -> {
            ensureTable();
            String sql = "SELECT * FROM " + metadata.getTableName();
            try (Connection conn = connection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                return mapRows(rs);
            } catch (SQLException e) {
                throw new RuntimeException("Failed to find all", e);
            }
        });
    }

    @Override
    public CompletableFuture<List<T>> find(Criteria criteria) {
        return find(criteria, null, -1);
    }

    @Override
    public CompletableFuture<List<T>> find(Criteria criteria, SortOrder sortOrder) {
        return find(criteria, sortOrder, -1);
    }

    @Override
    public CompletableFuture<List<T>> find(Criteria criteria, SortOrder sortOrder, int limit) {
        return CompletableFuture.supplyAsync(() -> {
            ensureTable();
            List<Object> params = new ArrayList<>();
            String whereClause = buildWhereClause(criteria, params);

            StringBuilder sql = new StringBuilder("SELECT * FROM ").append(metadata.getTableName());
            if (!whereClause.isEmpty()) {
                sql.append(" WHERE ").append(whereClause);
            }
            if (sortOrder != null) {
                sql.append(buildOrderClause(sortOrder));
            }
            if (limit > 0) {
                sql.append(" LIMIT ").append(limit);
            }

            try (Connection conn = connection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                for (int i = 0; i < params.size(); i++) {
                    setParameter(ps, i + 1, params.get(i));
                }
                try (ResultSet rs = ps.executeQuery()) {
                    return mapRows(rs);
                }
            } catch (SQLException e) {
                throw new RuntimeException("Failed to execute find query", e);
            }
        });
    }

    @Override
    public CompletableFuture<T> findOne(Criteria criteria) {
        return find(criteria, null, 1).thenApply(list -> list.isEmpty() ? null : list.getFirst());
    }

    @Override
    public CompletableFuture<T> save(T entity) {
        return CompletableFuture.supplyAsync(() -> {
            ensureTable();
            Object idValue = metadata.getIdValue(entity);
            boolean isAutoIncrement = metadata.getIdField().isAutoIncrement();

            if (isAutoIncrement && (idValue == null || (idValue instanceof Number n && n.longValue() == 0))) {
                return doInsert(entity, true);
            }

            // Upsert: try update, if no rows affected, insert
            if (idValue != null && doUpdate(entity) > 0) {
                return entity;
            }
            return doInsert(entity, false);
        });
    }

    private T doInsert(T entity, boolean autoIncrement) {
        List<FieldMapping> fieldsToInsert = autoIncrement
                ? metadata.getFields().stream().filter(f -> !f.isAutoIncrement()).toList()
                : metadata.getFields();

        StringBuilder sql = new StringBuilder("INSERT INTO ").append(metadata.getTableName()).append(" (");
        StringJoiner cols = new StringJoiner(", ");
        StringJoiner placeholders = new StringJoiner(", ");
        List<Object> values = new ArrayList<>();

        for (FieldMapping fm : fieldsToInsert) {
            cols.add(fm.columnName());
            placeholders.add("?");
            try {
                Object val = fm.field().get(entity);
                values.add(convertForSql(val));
            } catch (IllegalAccessException e) {
                throw new RuntimeException("Failed to read field: " + fm.field().getName(), e);
            }
        }

        sql.append(cols).append(") VALUES (").append(placeholders).append(")");

        try (Connection conn = connection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString(),
                     autoIncrement ? Statement.RETURN_GENERATED_KEYS : Statement.NO_GENERATED_KEYS)) {

            for (int i = 0; i < values.size(); i++) {
                setParameter(ps, i + 1, values.get(i));
            }
            ps.executeUpdate();

            if (autoIncrement) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        metadata.setIdValue(entity, keys.getLong(1));
                    }
                }
            }
            return entity;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to insert entity", e);
        }
    }

    private int doUpdate(T entity) {
        List<FieldMapping> nonIdFields = metadata.getFields().stream().filter(f -> !f.isId()).toList();
        if (nonIdFields.isEmpty()) return 0;

        StringBuilder sql = new StringBuilder("UPDATE ").append(metadata.getTableName()).append(" SET ");
        StringJoiner setClauses = new StringJoiner(", ");
        List<Object> values = new ArrayList<>();

        for (FieldMapping fm : nonIdFields) {
            setClauses.add(fm.columnName() + " = ?");
            try {
                values.add(convertForSql(fm.field().get(entity)));
            } catch (IllegalAccessException e) {
                throw new RuntimeException("Failed to read field: " + fm.field().getName(), e);
            }
        }

        sql.append(setClauses).append(" WHERE ").append(metadata.getIdField().columnName()).append(" = ?");
        values.add(convertForSql(metadata.getIdValue(entity)));

        try (Connection conn = connection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < values.size(); i++) {
                setParameter(ps, i + 1, values.get(i));
            }
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update entity", e);
        }
    }

    @Override
    public CompletableFuture<Void> delete(T entity) {
        return deleteById(metadata.getIdValue(entity));
    }

    @Override
    public CompletableFuture<Void> deleteById(Object id) {
        return CompletableFuture.runAsync(() -> {
            ensureTable();
            String sql = "DELETE FROM " + metadata.getTableName() + " WHERE " + metadata.getIdField().columnName() + " = ?";
            try (Connection conn = connection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                setParameter(ps, 1, id);
                ps.executeUpdate();
            } catch (SQLException e) {
                throw new RuntimeException("Failed to delete by ID", e);
            }
        });
    }

    @Override
    public CompletableFuture<Long> count() {
        return CompletableFuture.supplyAsync(() -> {
            ensureTable();
            String sql = "SELECT COUNT(*) FROM " + metadata.getTableName();
            try (Connection conn = connection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getLong(1);
                return 0L;
            } catch (SQLException e) {
                throw new RuntimeException("Failed to count", e);
            }
        });
    }

    @Override
    public CompletableFuture<Long> count(Criteria criteria) {
        return CompletableFuture.supplyAsync(() -> {
            ensureTable();
            List<Object> params = new ArrayList<>();
            String whereClause = buildWhereClause(criteria, params);

            String sql = "SELECT COUNT(*) FROM " + metadata.getTableName() + " WHERE " + whereClause;
            try (Connection conn = connection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                for (int i = 0; i < params.size(); i++) {
                    setParameter(ps, i + 1, params.get(i));
                }
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return rs.getLong(1);
                    return 0L;
                }
            } catch (SQLException e) {
                throw new RuntimeException("Failed to count with criteria", e);
            }
        });
    }

    // --- SQL helpers ---

    private String buildWhereClause(Criteria criteria, List<Object> params) {
        StringBuilder sb = new StringBuilder();

        for (int i = 0; i < criteria.getEntries().size(); i++) {
            if (i > 0) sb.append(" AND ");
            appendEntry(sb, criteria.getEntries().get(i), params);
        }

        for (LogicalGroup group : criteria.getGroups()) {
            if (!sb.isEmpty()) {
                sb.append(" ").append(group.operator().name()).append(" ");
            }
            sb.append("(");
            sb.append(buildWhereClause(group.criteria(), params));
            sb.append(")");
        }

        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    private void appendEntry(StringBuilder sb, CriteriaEntry entry, List<Object> params) {
        switch (entry.operator()) {
            case EQ -> {
                sb.append(entry.field()).append(" = ?");
                params.add(convertForSql(entry.value()));
            }
            case NE -> {
                sb.append(entry.field()).append(" != ?");
                params.add(convertForSql(entry.value()));
            }
            case GT -> {
                sb.append(entry.field()).append(" > ?");
                params.add(convertForSql(entry.value()));
            }
            case GTE -> {
                sb.append(entry.field()).append(" >= ?");
                params.add(convertForSql(entry.value()));
            }
            case LT -> {
                sb.append(entry.field()).append(" < ?");
                params.add(convertForSql(entry.value()));
            }
            case LTE -> {
                sb.append(entry.field()).append(" <= ?");
                params.add(convertForSql(entry.value()));
            }
            case LIKE -> {
                sb.append(entry.field()).append(" LIKE ?");
                params.add(entry.value());
            }
            case IN -> {
                List<?> values = (List<?>) entry.value();
                sb.append(entry.field()).append(" IN (");
                StringJoiner sj = new StringJoiner(", ");
                for (Object v : values) {
                    sj.add("?");
                    params.add(convertForSql(v));
                }
                sb.append(sj).append(")");
            }
            case IS_NULL -> sb.append(entry.field()).append(" IS NULL");
            case IS_NOT_NULL -> sb.append(entry.field()).append(" IS NOT NULL");
        }
    }

    private String buildOrderClause(SortOrder sortOrder) {
        if (sortOrder.getEntries().isEmpty()) return "";
        StringJoiner sj = new StringJoiner(", ");
        for (SortOrder.SortEntry e : sortOrder.getEntries()) {
            sj.add(e.field() + " " + e.direction().name());
        }
        return " ORDER BY " + sj;
    }

    private T mapRow(ResultSet rs) throws SQLException {
        Map<String, Object> map = new LinkedHashMap<>();
        for (FieldMapping fm : metadata.getFields()) {
            map.put(fm.columnName(), rs.getObject(fm.columnName()));
        }
        return metadata.fromMap(map);
    }

    private List<T> mapRows(ResultSet rs) throws SQLException {
        List<T> results = new ArrayList<>();
        while (rs.next()) {
            results.add(mapRow(rs));
        }
        return results;
    }

    private void setParameter(PreparedStatement ps, int index, Object value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.NULL);
        } else {
            ps.setObject(index, value);
        }
    }

    private Object convertForSql(Object value) {
        if (value instanceof java.util.UUID uuid) {
            return uuid.toString();
        }
        if (value instanceof Enum<?> e) {
            return e.name();
        }
        return value;
    }
}
