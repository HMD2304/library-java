package org.example.quanliphieumuon.util;

import vn.library.db.Database;

import java.sql.Connection;
import java.sql.SQLException;

public class DatabaseConnection {
    public static Connection getConnection() throws SQLException {
        return Database.configuredConnection();
    }
}
