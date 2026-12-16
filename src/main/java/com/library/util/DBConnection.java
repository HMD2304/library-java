package com.library.util;

import vn.library.db.Database;

import java.sql.Connection;
import java.sql.SQLException;

public class DBConnection {
    public static Connection getConnection() throws SQLException {
        return Database.configuredConnection();
    }
}
