package vn.library.ui;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import vn.library.app.LibraryApplication;
import vn.library.config.AppConfig;
import vn.library.dao.UserDao;
import vn.library.db.Database;
import vn.library.model.AppUser;
import vn.library.service.LoginService;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Optional;

public class LoginController {
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label messageLabel;

    @FXML
    private void handleLogin() {
        messageLabel.setText("");
        try {
            AppConfig config = AppConfig.load();
            Optional<AppUser> result = new LoginService(new UserDao(new Database(config)))
                    .authenticate(usernameField.getText(), passwordField.getText());
            if (result.isEmpty()) {
                messageLabel.setText("Tên đăng nhập hoặc mật khẩu chưa đúng.");
                return;
            }
            showHome(result.get());
        } catch (SQLException exception) {
            messageLabel.setText("Không kết nối được MySQL. Kiểm tra cấu hình database.");
        } catch (IOException exception) {
            messageLabel.setText("Không mở được màn hình chính.");
        }
    }

    private void showHome(AppUser user) throws IOException {
        LibraryApplication.showMainLayout(user);
    }
}
