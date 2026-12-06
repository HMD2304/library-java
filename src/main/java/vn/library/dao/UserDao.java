package vn.library.dao;

import vn.library.db.Database;
import vn.library.model.AppUser;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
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

    public boolean hasAnyUser() throws SQLException {
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT 1 FROM users LIMIT 1");
             ResultSet result = statement.executeQuery()) {
            return result.next();
        }
    }

    public void createAdmin(String username, String passwordHash, String fullName) throws SQLException {
        String sql = "INSERT INTO users (username, password_hash, full_name, role) VALUES (?, ?, ?, 'ADMIN')";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            statement.setString(2, passwordHash);
            statement.setString(3, fullName);
            statement.executeUpdate();
        }
    }

    public record Credential(AppUser user, String passwordHash) { }
}
