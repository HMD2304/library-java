package vn.library.app;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import vn.library.config.AppConfig;
import vn.library.dao.UserDao;
import vn.library.db.Database;
import vn.library.service.AdminBootstrapper;

import java.io.IOException;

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
            throw new IllegalStateException("Không thể khởi động ứng dụng. Kiểm tra MySQL và config/application.properties.", exception);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
