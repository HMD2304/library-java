package vn.library.ui;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import vn.library.app.LibraryApplication;
import vn.library.model.AppUser;

import java.io.IOException;

public class HomeController {
    @FXML private Label welcomeLabel;

    public void setUser(AppUser user) {
        welcomeLabel.setText("Xin chào, " + user.fullName() + " (" + user.role() + ")");
    }

    @FXML
    private void handleLogout() throws IOException {
        FXMLLoader loader = new FXMLLoader(LibraryApplication.class.getResource("/fxml/login-view.fxml"));
        Scene scene = new Scene(loader.load(), 900, 600);
        scene.getStylesheets().add(LibraryApplication.class.getResource("/css/app.css").toExternalForm());
        Stage stage = (Stage) welcomeLabel.getScene().getWindow();
        stage.setTitle("Library Management — Đăng nhập");
        stage.setScene(scene);
    }
}
