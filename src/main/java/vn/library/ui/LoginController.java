package vn.library.ui;

import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import vn.library.app.LibraryApplication;
import vn.library.config.AppConfig;
import vn.library.dao.UserDao;
import vn.library.db.Database;
import vn.library.model.AppUser;
import vn.library.service.LoginService;
import vn.library.service.ReaderRegistrationService;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Optional;

public class LoginController {
    private static final String READER_ROLE_LABEL = "Độc Giả";
    private static final String ADMIN_ROLE_LABEL = "Quản Trị Hệ Thống";

    @FXML private ComboBox<String> roleSelector;
    @FXML private VBox readerPanel;
    @FXML private VBox adminPanel;
    @FXML private TextField adminUsernameField;
    @FXML private PasswordField adminPasswordField;
    @FXML private Label adminMessageLabel;
    @FXML private TextField readerUsernameField;
    @FXML private PasswordField readerPasswordField;
    @FXML private Label readerMessageLabel;
    @FXML private Label readerFormTitle;
    @FXML private TextField registerFullNameField;
    @FXML private TextField registerUsernameField;
    @FXML private PasswordField registerPasswordField;
    @FXML private TextField registerPhoneField;
    @FXML private VBox readerLoginForm;
    @FXML private VBox readerRegisterForm;

    private UserDao userDao;

    @FXML
    private void initialize() {
        roleSelector.getItems().setAll(READER_ROLE_LABEL, ADMIN_ROLE_LABEL);
        roleSelector.setValue(READER_ROLE_LABEL);
        showReaderPanel();
    }

    private UserDao userDao() throws IOException {
        if (userDao == null) userDao = new UserDao(new Database(AppConfig.load()));
        return userDao;
    }

    @FXML
    private void handleRoleSelection() {
        if (ADMIN_ROLE_LABEL.equals(roleSelector.getValue())) {
            showAdminPanel();
        } else {
            showReaderPanel();
        }
    }

    private void showReaderPanel() {
        readerPanel.setVisible(true);
        readerPanel.setManaged(true);
        adminPanel.setVisible(false);
        adminPanel.setManaged(false);
        adminMessageLabel.setText("");
    }

    private void showAdminPanel() {
        adminPanel.setVisible(true);
        adminPanel.setManaged(true);
        readerPanel.setVisible(false);
        readerPanel.setManaged(false);
        readerMessageLabel.setText("");
    }

    @FXML
    private void handleAdminLogin() {
        adminMessageLabel.setText("");
        try {
            // The fixed administrator account is provisioned at application startup.
            Optional<AppUser> result = new LoginService(userDao()).authenticate(
                    adminUsernameField.getText(), adminPasswordField.getText());
            if (result.isEmpty() || !"ADMIN".equals(result.get().role())) {
                adminMessageLabel.setText("Thông tin quản trị viên không chính xác.");
                return;
            }
            LibraryApplication.showMainLayout(result.get());
        } catch (SQLException exception) {
            adminMessageLabel.setText("Không kết nối được MySQL. Kiểm tra cấu hình database.");
        } catch (IOException exception) {
            adminMessageLabel.setText("Không mở được màn hình quản trị.");
        }
    }

    @FXML
    private void handleReaderLogin() {
        readerMessageLabel.setText("");
        try {
            Optional<AppUser> result = new LoginService(userDao()).authenticate(
                    readerUsernameField.getText(), readerPasswordField.getText());
            if (result.isEmpty() || !"READER".equals(result.get().role())) {
                readerMessageLabel.setText("Tên đăng nhập hoặc mật khẩu không đúng. Nếu chưa có tài khoản, hãy đăng ký.");
                return;
            }
            LibraryApplication.showReaderHome(result.get());
        } catch (SQLException exception) {
            readerMessageLabel.setText("Không kết nối được MySQL. Kiểm tra cấu hình database.");
        } catch (IOException exception) {
            readerMessageLabel.setText("Không mở được màn hình độc giả.");
        }
    }

    @FXML
    private void showReaderRegistration() {
        readerMessageLabel.setText("");
        readerLoginForm.setVisible(false);
        readerLoginForm.setManaged(false);
        readerRegisterForm.setVisible(true);
        readerRegisterForm.setManaged(true);
        readerFormTitle.setText("TẠO TÀI KHOẢN ĐỘC GIẢ");
    }

    @FXML
    private void showReaderLogin() {
        readerMessageLabel.setText("");
        readerRegisterForm.setVisible(false);
        readerRegisterForm.setManaged(false);
        readerLoginForm.setVisible(true);
        readerLoginForm.setManaged(true);
        readerFormTitle.setText("ĐĂNG NHẬP ĐỘC GIẢ");
    }

    @FXML
    private void handleReaderRegistration() {
        readerMessageLabel.setText("");
        String fullName = registerFullNameField.getText() == null ? "" : registerFullNameField.getText().trim();
        String username = registerUsernameField.getText() == null ? "" : registerUsernameField.getText().trim();
        String phone = registerPhoneField.getText() == null ? "" : registerPhoneField.getText().trim();
        try {
            new ReaderRegistrationService(userDao()).register(
                    username, fullName, registerPasswordField.getText(), phone);
            readerUsernameField.setText(username);
            readerPasswordField.clear();
            registerFullNameField.clear();
            registerUsernameField.clear();
            registerPasswordField.clear();
            registerPhoneField.clear();
            showReaderLogin();
            readerMessageLabel.setText("Tạo tài khoản thành công. Thông tin đã được lưu, hãy đăng nhập.");
        } catch (IllegalArgumentException exception) {
            readerMessageLabel.setText(exception.getMessage());
        } catch (SQLException exception) {
            if (exception.getErrorCode() == 1062) {
                readerMessageLabel.setText("Tên đăng nhập đã được sử dụng. Hãy chọn tên khác.");
            } else {
                readerMessageLabel.setText("Không tạo được tài khoản. Hãy kiểm tra kết nối database.");
            }
        } catch (IOException exception) {
            readerMessageLabel.setText("Không đọc được cấu hình database.");
        }
    }
}
