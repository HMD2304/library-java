package vn.library.db;

import vn.library.config.AppConfig;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class Database {
    private final AppConfig config;

    public Database(AppConfig config) {
        this.config = config;
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(config.jdbcUrl(), config.databaseUser(), config.databasePassword());
    }

    public void checkConnection() throws SQLException {
        try (Connection ignored = getConnection()) {
            // Opening a connection is enough to validate the local setup.
        }
    }
}
