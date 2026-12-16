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
import vn.library.config.AppConfig;
import vn.library.dao.UserDao;
import vn.library.db.Database;
import vn.library.service.AdminBootstrapper;

import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.sql.SQLException;

public class

LibraryApplication extends Application {
    private static Stage primaryStage;

    @Override
    public void start(Stage stage) throws IOException {
        try {
            stage.initStyle(StageStyle.DECORATED);
            stage.setResizable(true);
            primaryStage = stage;
            AppConfig config = AppConfig.load();
            Database database = new Database(config);
            database.checkConnection();
            new AdminBootstrapper(config, new UserDao(database)).createInitialAdminIfNeeded();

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

    private static void showScene(String fxml, String stylesheet, double width, double height,
                                  String title, boolean maximize) throws IOException {
        if (primaryStage == null) throw new IOException("Cửa sổ ứng dụng chưa được khởi tạo.");
        Parent root = new FXMLLoader(LibraryApplication.class.getResource(fxml)).load();
        var screen = Screen.getPrimary().getVisualBounds();
        double sceneWidth = Math.min(width, screen.getWidth());
        double sceneHeight = Math.min(height, screen.getHeight());
        Scene scene = new Scene(root, sceneWidth, sceneHeight);
        scene.getStylesheets().add(LibraryApplication.class.getResource(stylesheet).toExternalForm());
        primaryStage.setTitle(title);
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
