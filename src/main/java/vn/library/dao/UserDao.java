package vn.library.dao;

import vn.library.db.CardNumbers;
import vn.library.db.Database;
import vn.library.model.AppUser;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.Optional;

public class UserDao {
    private final Database database;

    public UserDao(Database database) {
        this.database = database;
    }

    public Optional<Credential> findCredentialByUsername(String username) throws SQLException {
        String sql = "SELECT user_id, username, password_hash, full_name, role FROM users WHERE username = ? AND is_active = TRUE";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) return Optional.empty();
                AppUser user = new AppUser(result.getLong("user_id"), result.getString("username"),
                        result.getString("full_name"), result.getString("role"));
                return Optional.of(new Credential(user, result.getString("password_hash")));
            }
        }
    }

    /** Adds only the login fields needed by this version; safe to run on every startup. */
    public void ensureLoginSchema() throws SQLException {
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(
                "ALTER TABLE users MODIFY role ENUM('ADMIN','LIBRARIAN','READER') NOT NULL DEFAULT 'LIBRARIAN'")) {
            statement.executeUpdate();
        }
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(
                "ALTER TABLE users ADD COLUMN phone VARCHAR(25) NULL")) {
            statement.executeUpdate();
        } catch (SQLException exception) {
            if (exception.getErrorCode() != 1060) throw exception; // Column already exists.
        }
    }

    public void ensureFixedAdmin(String passwordHash) throws SQLException {
        String sql = "INSERT INTO users (username, password_hash, full_name, role, is_active) "
                + "VALUES ('qtv1', ?, 'Quản trị viên', 'ADMIN', TRUE) "
                + "ON DUPLICATE KEY UPDATE username = VALUES(username)";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, passwordHash);
            statement.executeUpdate();
        }
    }

    public void createReaderAccount(String username, String fullName, String passwordHash, String phone) throws SQLException {
        String userSql = "INSERT INTO users (username, password_hash, full_name, phone, role) VALUES (?, ?, ?, ?, 'READER')";
        try (Connection connection = database.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement user = connection.prepareStatement(userSql, PreparedStatement.RETURN_GENERATED_KEYS)) {
                user.setString(1, username);
                user.setString(2, passwordHash);
                user.setString(3, fullName);
                user.setString(4, phone);
                user.executeUpdate();
                long userId;
                try (ResultSet keys = user.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("Không tạo được mã tài khoản độc giả.");
                    userId = keys.getLong(1);
                }
                String card = CardNumbers.next(connection, userId);
                try (PreparedStatement reader = connection.prepareStatement(
                        "INSERT INTO readers (card_number, full_name, phone, user_id, membership_status, is_active) VALUES (?, ?, ?, ?, 'Đang hoạt động', TRUE)")) {
                    reader.setString(1, card);
                    reader.setString(2, fullName);
                    reader.setString(3, phone);
                    reader.setLong(4, userId);
                    reader.executeUpdate();
                }
                connection.commit();
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public boolean hasAnyUser() throws SQLException {
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT 1 FROM users LIMIT 1");
             ResultSet result = statement.executeQuery()) {
            return result.next();
        }
    }

    public void createAdmin(String username, String passwordHash, String fullName) throws SQLException {
        String sql = "INSERT INTO users (username, password_hash, full_name, role) VALUES (?, ?, ?, 'ADMIN')";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            statement.setString(2, passwordHash);
            statement.setString(3, fullName);
            statement.executeUpdate();
        }
    }

    public record Credential(AppUser user, String passwordHash) { }
}
