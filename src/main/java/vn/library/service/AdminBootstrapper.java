package vn.library.service;

import org.mindrot.jbcrypt.BCrypt;
import vn.library.config.AppConfig;
import vn.library.dao.UserDao;

import java.sql.SQLException;

public class AdminBootstrapper {
    private final AppConfig config;
    private final UserDao userDao;

    public AdminBootstrapper(AppConfig config, UserDao userDao) {
        this.config = config;
        this.userDao = userDao;
    }

    public void createInitialAdminIfNeeded() throws SQLException {
        if (userDao.hasAnyUser() || config.adminInitialPassword().isBlank()
                || config.adminInitialPassword().equals("CHANGE_ME_TO_A_PRIVATE_PASSWORD")) return;
        String hash = BCrypt.hashpw(config.adminInitialPassword(), BCrypt.gensalt(12));
        userDao.createAdmin(config.adminUsername(), hash, config.adminFullName());
    }
}
