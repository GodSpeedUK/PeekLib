package tech.aurasoftware.peeklib.database.connection;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.SQLException;

public abstract class SQLConnection implements DatabaseConnection {

    protected HikariDataSource dataSource;

    protected abstract void configureHikari(HikariConfig config);

    public String getAutoIncrementKeyword() {
        return "AUTO_INCREMENT";
    }

    @Override
    public void connect() {
        HikariConfig config = new HikariConfig();
        configureHikari(config);
        dataSource = new HikariDataSource(config);
    }

    @Override
    public void disconnect() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }

    @Override
    public boolean isConnected() {
        return dataSource != null && !dataSource.isClosed();
    }

    public Connection getConnection() throws SQLException {
        if (dataSource == null) {
            throw new SQLException("DataSource is not initialized. Call connect() first.");
        }
        return dataSource.getConnection();
    }
}
