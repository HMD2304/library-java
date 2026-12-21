package vn.library.service;

import org.mindrot.jbcrypt.BCrypt;
import vn.library.dao.UserDao;

import java.sql.SQLException;

public class ReaderRegistrationService {
    private final UserDao userDao;

    public ReaderRegistrationService(UserDao userDao) { this.userDao = userDao; }

    /**
     * Reader registration stores full name, username, password and phone; a library reader card is created in the same transaction.
     * No OTP or external phone verification is performed by this application.
     */
    public void register(String username, String fullName, String password, String phone) throws SQLException {
        String cleanUsername = username == null ? "" : username.trim();
        String cleanName = fullName == null ? "" : fullName.trim();
        String cleanPhone = phone == null ? "" : phone.replaceAll("[\\s-]", "");
        if (cleanUsername.isBlank() || cleanName.isBlank() || password == null || password.length() < 6 || cleanPhone.isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập đủ họ tên, tên đăng nhập, mật khẩu và số điện thoại; mật khẩu tối thiểu 6 ký tự.");
        }
        if (!cleanPhone.matches("\\d+")) {
            throw new IllegalArgumentException("Số điện thoại chỉ được nhập chữ số.");
        }
        userDao.createReaderAccount(cleanUsername, cleanName, BCrypt.hashpw(password, BCrypt.gensalt(12)), cleanPhone);
    }
}
