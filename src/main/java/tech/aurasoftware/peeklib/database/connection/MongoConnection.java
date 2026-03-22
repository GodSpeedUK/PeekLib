package tech.aurasoftware.peeklib.database.connection;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;

public class MongoConnection implements DatabaseConnection {

    private final String connectionString;
    private final String databaseName;
    private MongoClient client;
    private MongoDatabase database;

    public MongoConnection(String connectionString, String databaseName) {
        this.connectionString = connectionString;
        this.databaseName = databaseName;
    }

    public MongoConnection(String host, int port, String databaseName) {
        this("mongodb://" + host + ":" + port, databaseName);
    }

    public MongoConnection(String host, int port, String databaseName, String username, String password) {
        this("mongodb://" + username + ":" + password + "@" + host + ":" + port, databaseName);
    }

    @Override
    public void connect() {
        client = MongoClients.create(connectionString);
        database = client.getDatabase(databaseName);
    }

    @Override
    public void disconnect() {
        if (client != null) {
            client.close();
            client = null;
            database = null;
        }
    }

    @Override
    public boolean isConnected() {
        return client != null;
    }

    public MongoDatabase getDatabase() {
        if (database == null) {
            throw new IllegalStateException("MongoConnection is not connected. Call connect() first.");
        }
        return database;
    }

    public MongoClient getClient() {
        return client;
    }
}
