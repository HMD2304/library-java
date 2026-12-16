package com.thuvien;

import vn.library.db.Database;

import java.sql.Connection;
import java.sql.SQLException;

public class KetNoiCSDL {
    public static Connection layKetNoi() throws SQLException {
        return Database.configuredConnection();
    }
}
