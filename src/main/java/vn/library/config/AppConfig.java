package vn.library.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public record AppConfig(String jdbcUrl, String databaseUser, String databasePassword,
                        String adminUsername, String adminInitialPassword, String adminFullName) {
    public static AppConfig load() throws IOException {
        Properties properties = new Properties();
        Path localConfig = Path.of("config", "application.properties");
        if (Files.exists(localConfig)) {
            try (InputStream input = Files.newInputStream(localConfig)) {
                properties.load(input);
            }
        }
        return new AppConfig(
                value("DB_URL", properties, "db.url", "jdbc:mysql://localhost:3306/library_management?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Ho_Chi_Minh"),
                value("DB_USERNAME", properties, "db.username", "root"),
                value("DB_PASSWORD", properties, "db.password", ""),
                value("ADMIN_USERNAME", properties, "admin.username", "admin"),
                value("ADMIN_INITIAL_PASSWORD", properties, "admin.initial-password", ""),
                value("ADMIN_FULL_NAME", properties, "admin.full-name", "Library Administrator")
        );
    }

    private static String value(String envName, Properties properties, String key, String fallback) {
        String fromEnvironment = System.getenv(envName);
        return fromEnvironment != null ? fromEnvironment : properties.getProperty(key, fallback);
    }
}
