package vn.library.service;

import org.mindrot.jbcrypt.BCrypt;
import vn.library.dao.UserDao;
import vn.library.model.AppUser;

import java.sql.SQLException;
import java.util.Optional;

public class LoginService {
    private final UserDao userDao;

    public LoginService(UserDao userDao) {
        this.userDao = userDao;
    }

    public Optional<AppUser> authenticate(String username, String password) throws SQLException {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) return Optional.empty();
        return userDao.findCredentialByUsername(username.trim())
                .filter(credential -> BCrypt.checkpw(password, credential.passwordHash()))
                .map(UserDao.Credential::user);
    }
}
