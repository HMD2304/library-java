package vn.library.app;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Alert;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Screen;
import javafx.scene.Parent;
import com.library.controller.MainController;
import org.mindrot.jbcrypt.BCrypt;
import vn.library.model.AppUser;
import vn.library.config.AppConfig;
import vn.library.dao.UserDao;
import vn.library.db.Database;
import vn.library.db.CardNumbers;

import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.sql.SQLException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import vn.library.ui.ReaderHomeController;
public class

LibraryApplication extends Application {
    private static Stage primaryStage;
    private static FileChannel instanceChannel;
    private static FileLock instanceLock;

    @Override
    public void start(Stage stage) throws IOException {
        try {
            Path lockPath = Path.of(System.getProperty("java.io.tmpdir"), "libracore-library-management.lock");
            instanceChannel = FileChannel.open(lockPath, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
            instanceLock = instanceChannel.tryLock();
            if (instanceLock == null) {
                Alert alreadyRunning = new Alert(Alert.AlertType.INFORMATION);
                alreadyRunning.setTitle("Ứng dụng đang chạy");
                alreadyRunning.setHeaderText("LibraCore đã được mở");
                alreadyRunning.setContentText("Hãy chuyển sang cửa sổ thư viện đang mở thay vì khởi chạy thêm một cửa sổ.");
                alreadyRunning.showAndWait();
                javafx.application.Platform.exit();
                return;
            }
            stage.initStyle(StageStyle.DECORATED);
            stage.setResizable(true);
            primaryStage = stage;
            AppConfig config = AppConfig.load();
            Database database = new Database(config);
            database.checkConnection();
            UserDao userDao = new UserDao(database);
            userDao.ensureLoginSchema();
            try (var connection = database.getConnection();
                 var statement = connection.createStatement()) {
                try {
                    statement.executeUpdate("ALTER TABLE books ADD COLUMN cover_path VARCHAR(500) NULL");
                } catch (SQLException migrationException) {
                    // MySQL error 1060 means the column already exists.
                    if (migrationException.getErrorCode() != 1060) throw migrationException;
                }
                statement.executeUpdate("""
                    CREATE OR REPLACE VIEW sach AS
                    SELECT book_id AS ma_sach, title AS ten_sach, author AS tac_gia,
                           category_id AS ma_the_loai, publisher AS nha_xuat_ban,
                           publication_year AS nam_xuat_ban, total_copies AS so_luong_tong,
                           available_copies AS so_luong_con, shelf_location AS vi_tri_ke,
                           description AS mo_ta, cover_path AS cover_path,
                           is_active AS trang_thai, updated_at AS ngay_cap_nhat
                    FROM books
                    """);
            }
            try (var connection = database.getConnection(); var statement = connection.createStatement()) {
                try { statement.executeUpdate("ALTER TABLE readers ADD COLUMN phone_cccd VARCHAR(20) NULL"); }
                catch (SQLException e) { if (e.getErrorCode() != 1060) throw e; }
                try { statement.executeUpdate("ALTER TABLE readers ADD COLUMN user_id BIGINT NULL UNIQUE"); }
                catch (SQLException e) { if (e.getErrorCode() != 1060) throw e; }
                try { statement.executeUpdate("ALTER TABLE books DROP COLUMN isbn"); }
                catch (SQLException e) { if (e.getErrorCode() != 1091 && e.getErrorCode() != 1054) throw e; }
                try { statement.executeUpdate("ALTER TABLE readers DROP COLUMN email"); }
                catch (SQLException e) { if (e.getErrorCode() != 1091 && e.getErrorCode() != 1054) throw e; }
                try { statement.executeUpdate("ALTER TABLE users DROP COLUMN email"); }
                catch (SQLException e) { if (e.getErrorCode() != 1091 && e.getErrorCode() != 1054) throw e; }
                // Nới rộng cột để nhập SĐT/CCCD dài không bị lỗi "Data too long".
                statement.executeUpdate("ALTER TABLE readers MODIFY phone VARCHAR(255) NULL");
                statement.executeUpdate("ALTER TABLE readers MODIFY phone_cccd VARCHAR(255) NULL");
                statement.executeUpdate("ALTER TABLE users MODIFY phone VARCHAR(255) NULL");
                statement.executeUpdate("""
                    UPDATE IGNORE readers r JOIN users u
                      ON r.full_name = u.full_name AND r.phone = u.phone AND u.role = 'READER'
                    SET r.user_id = u.user_id
                    WHERE r.user_id IS NULL
                    """);
                // Tạo hồ sơ cho tài khoản độc giả chưa có, mã thẻ không trùng.
                try (var missing = statement.executeQuery("""
                        SELECT u.user_id, u.full_name, u.phone
                        FROM users u LEFT JOIN readers r ON r.user_id = u.user_id
                        WHERE u.role = 'READER' AND r.reader_id IS NULL
                        """);
                     var insert = connection.prepareStatement(
                        "INSERT INTO readers (card_number, full_name, phone, user_id, membership_status, is_active) VALUES (?, ?, ?, ?, 'Đang hoạt động', TRUE)")) {
                    while (missing.next()) {
                        insert.setString(1, CardNumbers.next(connection, missing.getLong("user_id")));
                        insert.setString(2, missing.getString("full_name"));
                        insert.setString(3, missing.getString("phone"));
                        insert.setLong(4, missing.getLong("user_id"));
                        insert.executeUpdate();
                    }
                };
            }
            vn.library.db.LoanTickets.ensureSchema(database);
            userDao.ensureFixedAdmin(BCrypt.hashpw("qtv1234", BCrypt.gensalt(12)));

            showLoginScreen();
        } catch (Exception exception) {
            exception.printStackTrace();
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Không thể khởi động ứng dụng");
            alert.setHeaderText("Chưa kết nối được với hệ thống thư viện");
            alert.setContentText(startupHelp(exception));
            alert.showAndWait();
        }
    }

    public static void showLoginScreen() throws IOException {
        showScene("/fxml/login-view.fxml", "/css/app.css", 900, 600, "Library Management — Đăng nhập", false);
    }

    public static void showMainLayout(vn.library.model.AppUser user) throws IOException {
        MainController.setSignedInUser(user);
        showScene("/com/library/view/MainLayout.fxml", "/com/library/css/styles.css", 1280, 780,
                "Library Management — Quản lý thư viện", true);
    }

    public static void showReaderHome(AppUser user) throws IOException {
        ReaderHomeController.setSignedInUser(user);
        showScene("/fxml/reader-home-view.fxml", "/css/app.css", 1280, 850,
                "Library Management — Khu vực độc giả", false);
    }

    private static void showScene(String fxml, String stylesheet, double width, double height,
                                  String title, boolean maximize) throws IOException {
        if (primaryStage == null) throw new IOException("Cửa sổ ứng dụng chưa được khởi tạo.");
        Parent root = new FXMLLoader(LibraryApplication.class.getResource(fxml)).load();
        String css = LibraryApplication.class.getResource(stylesheet).toExternalForm();
        String theme = LibraryApplication.class.getResource("/css/library-theme.css").toExternalForm();
        java.util.List<String> sheets = stylesheet.equals("/com/library/css/styles.css")
                ? java.util.List.of(css, LibraryApplication.class.getResource("/com/library/css/quanlysach.css").toExternalForm(), theme)
                : java.util.List.of(css, theme);
        primaryStage.setTitle(title);
        Scene current = primaryStage.getScene();
        if (current != null) {
            // Chỉ thay nội dung, giữ nguyên kích thước và trạng thái phóng to của cửa sổ.
            current.getStylesheets().setAll(sheets);
            current.setRoot(root);
            return;
        }
        var screen = Screen.getPrimary().getVisualBounds();
        Scene scene = new Scene(root, Math.min(width, screen.getWidth()), Math.min(height, screen.getHeight()));
        scene.getStylesheets().addAll(sheets);
        primaryStage.setScene(scene);
        primaryStage.setMinWidth(Math.min(960, screen.getWidth()));
        primaryStage.setMinHeight(Math.min(640, screen.getHeight()));
        primaryStage.setMaximized(maximize);
        primaryStage.centerOnScreen();
        primaryStage.show();
    }

    private String startupHelp(Exception exception) {
        Throwable cause = exception;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }

        if (cause instanceof SQLException sqlException) {
            if (sqlException.getErrorCode() == 1045) {
                return "MySQL từ chối tài khoản. Hãy kiểm tra db.username và db.password trong "
                        + "config/application.properties.";
            }
            if (sqlException.getErrorCode() == 1049) {
                return "Chưa có database library_management. Hãy chạy database/schema.sql trong MySQL Workbench.";
            }
            if (sqlException.getSQLState() != null && sqlException.getSQLState().startsWith("08")) {
                return "Không kết nối được MySQL. Hãy bật MySQL và kiểm tra db.url, cổng 3306, "
                        + "db.username và db.password trong config/application.properties.";
            }
        }

        if (cause instanceof ConnectException || cause instanceof SocketTimeoutException) {
            return "Không kết nối được MySQL tại địa chỉ/cổng đã cấu hình. Hãy bật MySQL và kiểm tra "
                    + "db.url trong config/application.properties.";
        }

        if (cause instanceof IOException) {
            return "Không đọc được cấu hình hoặc giao diện. Hãy mở dự án từ thư mục gốc bằng IntelliJ IDEA "
                    + "và kiểm tra config/application.properties.";
        }
        return "Hãy chạy database/schema.sql, tạo config/application.properties từ file mẫu, "
                + "rồi thử mở lại ứng dụng. Chi tiết lỗi có trong cửa sổ Run của IntelliJ IDEA.";
    }

    public static void main(String[] args) {
        launch(args);
    }
}
