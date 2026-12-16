package vn.library.service;

import org.junit.jupiter.api.Test;
import org.mindrot.jbcrypt.BCrypt;
import vn.library.config.AppConfig;
import vn.library.dao.UserDao;
import vn.library.model.AppUser;

import java.sql.SQLException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoginAndBootstrapTest {

    @Test
    void authenticateSucceedsWithTrimmedUsernameAndMatchingPassword() throws SQLException {
        String hash = BCrypt.hashpw("secret-pass", BCrypt.gensalt(4));
        AppUser expected = new AppUser(1L, "admin", "Library Administrator", "ADMIN");
        StubUserDao dao = new StubUserDao(true, new UserDao.Credential(expected, hash));
        LoginService service = new LoginService(dao);

        Optional<AppUser> result = service.authenticate("  admin  ", "secret-pass");

        assertTrue(result.isPresent());
        assertEquals("admin", result.get().username());
        assertEquals("admin", dao.lastLookedUpUsername);
    }

    @Test
    void authenticateRejectsWrongPasswordAndBlankInputs() throws SQLException {
        String hash = BCrypt.hashpw("secret-pass", BCrypt.gensalt(4));
        AppUser user = new AppUser(1L, "admin", "Library Administrator", "ADMIN");
        StubUserDao dao = new StubUserDao(true, new UserDao.Credential(user, hash));
        LoginService service = new LoginService(dao);

        assertTrue(service.authenticate("admin", "wrong-pass").isEmpty());
        assertTrue(service.authenticate("   ", "secret-pass").isEmpty());
        assertTrue(service.authenticate("admin", "").isEmpty());
        assertTrue(service.authenticate(null, null).isEmpty());
    }

    @Test
    void bootstrapCreatesHashedAdminOnlyWhenTableIsEmptyAndPasswordIsConfigured() throws SQLException {
        StubUserDao emptyDao = new StubUserDao(false, null);
        AppConfig validConfig = new AppConfig("jdbc:mysql://localhost:3306/library_management", "root", "",
                "admin", "my-initial-pass", "Library Administrator");

        new AdminBootstrapper(validConfig, emptyDao).createInitialAdminIfNeeded();

        assertEquals("admin", emptyDao.createdUsername);
        assertEquals("Library Administrator", emptyDao.createdFullName);
        assertNotNull(emptyDao.createdHash);
        assertTrue(BCrypt.checkpw("my-initial-pass", emptyDao.createdHash));

        StubUserDao populatedDao = new StubUserDao(true, null);
        new AdminBootstrapper(validConfig, populatedDao).createInitialAdminIfNeeded();
        assertFalse(populatedDao.createdCalled);

        StubUserDao placeholderDao = new StubUserDao(false, null);
        AppConfig placeholderConfig = new AppConfig("jdbc:mysql://localhost:3306/library_management", "root", "",
                "admin", "CHANGE_ME_TO_A_PRIVATE_PASSWORD", "Library Administrator");
        new AdminBootstrapper(placeholderConfig, placeholderDao).createInitialAdminIfNeeded();
        assertFalse(placeholderDao.createdCalled);
    }

    private static class StubUserDao extends UserDao {
        private final boolean anyUser;
        private final Credential credential;
        String lastLookedUpUsername;
        boolean createdCalled;
        String createdUsername;
        String createdHash;
        String createdFullName;

        StubUserDao(boolean anyUser, Credential credential) {
            super(null);
            this.anyUser = anyUser;
            this.credential = credential;
        }

        @Override
        public Optional<Credential> findCredentialByUsername(String username) {
            lastLookedUpUsername = username;
            if (credential != null && credential.user().username().equals(username)) {
                return Optional.of(credential);
            }
            return Optional.empty();
        }

        @Override
        public boolean hasAnyUser() {
            return anyUser;
        }

        @Override
        public void createAdmin(String username, String passwordHash, String fullName) {
            createdCalled = true;
            createdUsername = username;
            createdHash = passwordHash;
            createdFullName = fullName;
        }
    }
}
