package vn.library.ui;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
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
        FXMLLoader loader = new FXMLLoader(LibraryApplication.class.getResource("/fxml/home-view.fxml"));
        Scene scene = new Scene(loader.load(), 900, 600);
        scene.getStylesheets().add(LibraryApplication.class.getResource("/css/app.css").toExternalForm());
        HomeController controller = loader.getController();
        controller.setUser(user);
        Stage stage = (Stage) usernameField.getScene().getWindow();
        stage.setTitle("Library Management — Trang chủ");
        stage.setScene(scene);
    }
}
