package tech.aurasoftware.peeklib.database;

import tech.aurasoftware.peeklib.database.connection.DatabaseConnection;
import tech.aurasoftware.peeklib.database.connection.MongoConnection;
import tech.aurasoftware.peeklib.database.connection.SQLConnection;
import tech.aurasoftware.peeklib.database.repository.MongoRepository;
import tech.aurasoftware.peeklib.database.repository.Repository;
import tech.aurasoftware.peeklib.database.repository.SQLRepository;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class DatabaseManager {

    private final DatabaseConnection connection;
    private final Map<Class<?>, EntityMetadata<?>> metadataCache = new ConcurrentHashMap<>();
    private final Map<Class<?>, Repository<?>> repositoryCache = new ConcurrentHashMap<>();

    public DatabaseManager(DatabaseConnection connection) {
        this.connection = connection;
    }

    public void connect() {
        connection.connect();
    }

    public void disconnect() {
        connection.disconnect();
    }

    public boolean isConnected() {
        return connection.isConnected();
    }

    @SuppressWarnings("unchecked")
    public <T> EntityMetadata<T> getMetadata(Class<T> entityClass) {
        return (EntityMetadata<T>) metadataCache.computeIfAbsent(entityClass, EntityMetadata::of);
    }

    @SuppressWarnings("unchecked")
    public <T> Repository<T> getRepository(Class<T> entityClass) {
        return (Repository<T>) repositoryCache.computeIfAbsent(entityClass, clazz -> {
            EntityMetadata<T> metadata = getMetadata(entityClass);
            if (connection instanceof SQLConnection sqlConn) {
                return new SQLRepository<>(sqlConn, metadata);
            } else if (connection instanceof MongoConnection mongoConn) {
                return new MongoRepository<>(mongoConn, metadata);
            }
            throw new IllegalStateException("Unsupported connection type: " + connection.getClass().getName());
        });
    }

    public DatabaseConnection getConnection() {
        return connection;
    }
}
