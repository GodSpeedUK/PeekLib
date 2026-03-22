package tech.aurasoftware.peeklib.database.connection;

public interface DatabaseConnection {

    void connect();

    void disconnect();

    boolean isConnected();
}
