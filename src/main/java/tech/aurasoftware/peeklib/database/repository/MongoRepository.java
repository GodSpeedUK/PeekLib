package tech.aurasoftware.peeklib.database.repository;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.Sorts;
import org.bson.Document;
import org.bson.conversions.Bson;
import tech.aurasoftware.peeklib.database.EntityMetadata;
import tech.aurasoftware.peeklib.database.EntityMetadata.FieldMapping;
import tech.aurasoftware.peeklib.database.connection.MongoConnection;
import tech.aurasoftware.peeklib.database.query.Criteria;
import tech.aurasoftware.peeklib.database.query.Criteria.CriteriaEntry;
import tech.aurasoftware.peeklib.database.query.Criteria.LogicalGroup;
import tech.aurasoftware.peeklib.database.query.SortOrder;

import java.util.*;
import java.util.concurrent.CompletableFuture;

public class MongoRepository<T> implements Repository<T> {

    private final MongoConnection connection;
    private final EntityMetadata<T> metadata;
    private MongoCollection<Document> collection;

    public MongoRepository(MongoConnection connection, EntityMetadata<T> metadata) {
        this.connection = connection;
        this.metadata = metadata;
    }

    private MongoCollection<Document> getCollection() {
        if (collection == null) {
            collection = connection.getDatabase().getCollection(metadata.getTableName());
        }
        return collection;
    }

    @Override
    public CompletableFuture<T> findById(Object id) {
        return CompletableFuture.supplyAsync(() -> {
            Document doc = getCollection().find(Filters.eq("_id", convertForMongo(id))).first();
            return doc != null ? fromDocument(doc) : null;
        });
    }

    @Override
    public CompletableFuture<List<T>> findAll() {
        return CompletableFuture.supplyAsync(() -> {
            List<T> results = new ArrayList<>();
            for (Document doc : getCollection().find()) {
                results.add(fromDocument(doc));
            }
            return results;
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
            Bson filter = buildFilter(criteria);
            var findIterable = getCollection().find(filter);

            if (sortOrder != null) {
                findIterable = findIterable.sort(buildSort(sortOrder));
            }
            if (limit > 0) {
                findIterable = findIterable.limit(limit);
            }

            List<T> results = new ArrayList<>();
            for (Document doc : findIterable) {
                results.add(fromDocument(doc));
            }
            return results;
        });
    }

    @Override
    public CompletableFuture<T> findOne(Criteria criteria) {
        return CompletableFuture.supplyAsync(() -> {
            Bson filter = buildFilter(criteria);
            Document doc = getCollection().find(filter).first();
            return doc != null ? fromDocument(doc) : null;
        });
    }

    @Override
    public CompletableFuture<T> save(T entity) {
        return CompletableFuture.supplyAsync(() -> {
            Document doc = toDocument(entity);
            Object id = convertForMongo(metadata.getIdValue(entity));
            getCollection().replaceOne(
                    Filters.eq("_id", id),
                    doc,
                    new ReplaceOptions().upsert(true)
            );
            return entity;
        });
    }

    @Override
    public CompletableFuture<Void> delete(T entity) {
        return deleteById(metadata.getIdValue(entity));
    }

    @Override
    public CompletableFuture<Void> deleteById(Object id) {
        return CompletableFuture.runAsync(() ->
                getCollection().deleteOne(Filters.eq("_id", convertForMongo(id)))
        );
    }

    @Override
    public CompletableFuture<Long> count() {
        return CompletableFuture.supplyAsync(() -> getCollection().countDocuments());
    }

    @Override
    public CompletableFuture<Long> count(Criteria criteria) {
        return CompletableFuture.supplyAsync(() ->
                getCollection().countDocuments(buildFilter(criteria))
        );
    }

    // --- Mongo helpers ---

    private Document toDocument(T entity) {
        Document doc = new Document();
        for (FieldMapping fm : metadata.getFields()) {
            try {
                Object value = fm.field().get(entity);
                String key = fm.isId() ? "_id" : fm.columnName();
                doc.put(key, convertForMongo(value));
            } catch (IllegalAccessException e) {
                throw new RuntimeException("Failed to read field: " + fm.field().getName(), e);
            }
        }
        return doc;
    }

    private T fromDocument(Document doc) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (FieldMapping fm : metadata.getFields()) {
            String key = fm.isId() ? "_id" : fm.columnName();
            map.put(fm.columnName(), doc.get(key));
        }
        return metadata.fromMap(map);
    }

    private Object convertForMongo(Object value) {
        if (value instanceof java.util.UUID uuid) {
            return uuid.toString();
        }
        if (value instanceof Enum<?> e) {
            return e.name();
        }
        return value;
    }

    @SuppressWarnings("unchecked")
    private Bson buildFilter(Criteria criteria) {
        List<Bson> filters = new ArrayList<>();

        for (CriteriaEntry entry : criteria.getEntries()) {
            String field = entry.field().equals(metadata.getIdField().columnName()) ? "_id" : entry.field();
            filters.add(entryToFilter(field, entry));
        }

        for (LogicalGroup group : criteria.getGroups()) {
            Bson groupFilter = buildFilter(group.criteria());
            filters.add(groupFilter);
        }

        if (filters.isEmpty()) {
            return new Document();
        }

        // Check if we need OR logic
        boolean hasOr = criteria.getGroups().stream()
                .anyMatch(g -> g.operator() == Criteria.LogicalOperator.OR);

        if (hasOr) {
            return Filters.or(filters);
        }
        return filters.size() == 1 ? filters.getFirst() : Filters.and(filters);
    }

    @SuppressWarnings("unchecked")
    private Bson entryToFilter(String field, CriteriaEntry entry) {
        return switch (entry.operator()) {
            case EQ -> Filters.eq(field, convertForMongo(entry.value()));
            case NE -> Filters.ne(field, convertForMongo(entry.value()));
            case GT -> Filters.gt(field, (Comparable<?>) entry.value());
            case GTE -> Filters.gte(field, (Comparable<?>) entry.value());
            case LT -> Filters.lt(field, (Comparable<?>) entry.value());
            case LTE -> Filters.lte(field, (Comparable<?>) entry.value());
            case LIKE -> Filters.regex(field, entry.value().toString().replace("%", ".*"));
            case IN -> Filters.in(field, (List<?>) entry.value());
            case IS_NULL -> Filters.eq(field, null);
            case IS_NOT_NULL -> Filters.ne(field, null);
        };
    }

    private Bson buildSort(SortOrder sortOrder) {
        List<Bson> sorts = new ArrayList<>();
        for (SortOrder.SortEntry e : sortOrder.getEntries()) {
            String field = e.field().equals(metadata.getIdField().columnName()) ? "_id" : e.field();
            sorts.add(e.direction() == SortOrder.Direction.ASC ? Sorts.ascending(field) : Sorts.descending(field));
        }
        return Sorts.orderBy(sorts);
    }
}
