package tech.aurasoftware.peeklib.database.connection;

import com.zaxxer.hikari.HikariConfig;

import java.io.File;
import java.io.IOException;

public class SQLiteConnection extends SQLConnection {

    private final File databaseFile;

    public SQLiteConnection(File databaseFile) {
        this.databaseFile = databaseFile;
    }

    @Override
    protected void configureHikari(HikariConfig config) {
        ensureFileExists();
        config.setJdbcUrl("jdbc:sqlite:" + databaseFile.getAbsolutePath());
        config.setDriverClassName("org.sqlite.JDBC");
        config.setMaximumPoolSize(1);
        config.setMinimumIdle(1);
        config.setIdleTimeout(300000);
        config.setConnectionTimeout(10000);
        config.setMaxLifetime(600000);
    }

    @Override
    public String getAutoIncrementKeyword() {
        return "AUTOINCREMENT";
    }

    private void ensureFileExists() {
        File parent = databaseFile.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        if (!databaseFile.exists()) {
            try {
                databaseFile.createNewFile();
            } catch (IOException e) {
                throw new RuntimeException("Failed to create SQLite database file: " + databaseFile.getAbsolutePath(), e);
            }
        }
    }

    public File getDatabaseFile() {
        return databaseFile;
    }
}
