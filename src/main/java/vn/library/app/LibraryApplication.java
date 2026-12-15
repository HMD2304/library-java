package vn.library.app;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Alert;
import javafx.scene.Scene;
import javafx.stage.Stage;
import vn.library.config.AppConfig;
import vn.library.dao.UserDao;
import vn.library.db.Database;
import vn.library.service.AdminBootstrapper;

import java.io.IOException;
import java.sql.SQLException;

public class LibraryApplication extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        try {
            AppConfig config = AppConfig.load();
            Database database = new Database(config);
            database.checkConnection();
            new AdminBootstrapper(config, new UserDao(database)).createInitialAdminIfNeeded();

            FXMLLoader loader = new FXMLLoader(LibraryApplication.class.getResource("/fxml/login-view.fxml"));
            Scene scene = new Scene(loader.load(), 900, 600);
            scene.getStylesheets().add(LibraryApplication.class.getResource("/css/app.css").toExternalForm());
            stage.setTitle("Library Management — Đăng nhập");
            stage.setMinWidth(720);
            stage.setMinHeight(500);
            stage.setScene(scene);
            stage.show();
        } catch (Exception exception) {
            exception.printStackTrace();
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Không thể khởi động ứng dụng");
            alert.setHeaderText("Chưa kết nối được với hệ thống thư viện");
            alert.setContentText(startupHelp(exception));
            alert.showAndWait();
        }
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
