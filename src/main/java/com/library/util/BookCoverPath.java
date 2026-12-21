package com.library.util;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Resolves book-cover paths consistently for both the admin and reader screens.
 * Supports legacy absolute paths and relative paths saved by older versions.
 */
public final class BookCoverPath {
    private BookCoverPath() {}

    public static Path resolve(String storedPath) {
        if (storedPath == null || storedPath.isBlank()) return null;
        try {
            Path stored = Path.of(storedPath.trim());
            if (Files.isRegularFile(stored)) return stored.toAbsolutePath().normalize();

            // Legacy absolute path may point to a previous project location.
            Path filename = stored.getFileName();
            if (filename == null) return null;

            Path projectRelative = Path.of("data", "book-covers", filename.toString());
            if (Files.isRegularFile(projectRelative)) return projectRelative.toAbsolutePath().normalize();

            // Also support a relative path stored directly in the database.
            if (!stored.isAbsolute()) {
                Path fromWorkingDirectory = Path.of("").toAbsolutePath().resolve(stored).normalize();
                if (Files.isRegularFile(fromWorkingDirectory)) return fromWorkingDirectory;
            }
        } catch (Exception ignored) {
            // Invalid paths are treated as missing covers.
        }
        return null;
    }

    public static String storeRelative(Path path) {
        try {
            return Path.of("data", "book-covers", path.getFileName().toString())
                    .toString().replace('\\', '/');
        } catch (Exception ex) {
            return path.toString();
        }
    }
}
