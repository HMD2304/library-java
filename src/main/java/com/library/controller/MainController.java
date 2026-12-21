package com.library.controller;

import vn.library.app.LibraryApplication;
import vn.library.model.AppUser;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class MainController {
    private static AppUser signedInUser;

    @FXML private Button btnDashboard;
    @FXML private Button btnBooks;
    @FXML private Button btnReaders;
    @FXML private Button btnBorrowReturn;

    @FXML private Label lblCurrentUser;
    @FXML private Label lblPageTitle;
    @FXML private Label lblPageSubtitle;
    @FXML private Label lblCurrentDate;
    @FXML private TextField txtGlobalSearch;
    @FXML private StackPane contentArea;

    private List<Button> navButtons;

    public static void setSignedInUser(AppUser user) { signedInUser = user; }
    public static long signedInUserId() { return signedInUser == null ? 0 : signedInUser.id(); }
    public static boolean isAdmin() { return signedInUser != null && "ADMIN".equalsIgnoreCase(signedInUser.role()); }

    @FXML
    public void initialize() {
        navButtons = List.of(btnDashboard, btnBooks, btnReaders, btnBorrowReturn);
        lblCurrentUser.setText(signedInUser == null ? "Thủ thư" : signedInUser.fullName() + " (" + signedInUser.role() + ")");

        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        lblCurrentDate.setText("📅  " + today);

        // Mặc định mở Dashboard khi vào trang chủ
        openDashboard();
    }

    @FXML
    public void openDashboard() {
        loadView(
                "/com/library/view/DashboardView.fxml",
                "Dashboard Thống Kê",
                "Tổng quan số liệu sách, độc giả và trạng thái mượn – trả",
                btnDashboard,
                "Thành viên 2"
        );
    }

    @FXML
    public void openBooks() {
        loadView(
                "/com/library/view/BookView.fxml",
                "Quản lý Sách & Thể loại",
                "Thêm mới, cập nhật, ngừng sử dụng và tra cứu đầu sách",
                btnBooks,
                "Thành viên 3"
        );
    }

    @FXML
    public void openReaders() {
        loadView(
                "/com/library/view/ReaderView.fxml",
                "Quản lý Độc giả",
                "Quản lý hồ sơ độc giả và thông tin bạn đọc",
                btnReaders,
                "Thành viên 4"
        );
    }

    @FXML
    public void openBorrowReturn() {
        loadView(
                "/com/library/view/BorrowReturnView.fxml",
                "Quản lý Mượn – Trả Sách",
                "Lập phiếu mượn, ghi nhận trả sách và theo dõi quá hạn",
                btnBorrowReturn,
                "Thành viên 5"
        );
    }

    @FXML
    private void handleGlobalSearch() {
        String keyword = txtGlobalSearch.getText().trim();
        if (keyword.isEmpty()) return;

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Tìm kiếm nhanh");
        alert.setHeaderText("Từ khóa tra cứu: \"" + keyword + "\"");
        alert.setContentText("Hãy mở mục Sách, Độc giả hoặc Mượn – Trả để tìm trong dữ liệu tương ứng.");
        alert.showAndWait();
    }

    private void loadView(String fxmlPath, String title, String subtitle, Button activeBtn, String ownerMember) {
        setActiveButton(activeBtn);
        lblPageTitle.setText(title);
        lblPageSubtitle.setText(subtitle);

        try {
            URL resource = getClass().getResource(fxmlPath);
            if (resource == null) {
                showLoadError(title, "Không tìm thấy giao diện: " + fxmlPath);
                return;
            }
            Node view = FXMLLoader.load(resource);
            contentArea.getChildren().setAll(view);
        } catch (Exception e) {
            e.printStackTrace();
            Throwable root = e;
            while (root.getCause() != null && root.getCause() != root) root = root.getCause();
            String detail = root.getMessage();
            if (detail == null || detail.isBlank()) detail = e.toString();
            showLoadError(title, detail);
        }
    }

    private void showLoadError(String title, String detail) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Không mở được chức năng");
        alert.setHeaderText(title);
        alert.setContentText(detail == null ? "Kiểm tra lỗi trong cửa sổ Run của IntelliJ IDEA." : detail);
        alert.showAndWait();
    }

    private void setActiveButton(Button activeBtn) {
        for (Button btn : navButtons) {
            btn.getStyleClass().removeAll("nav-btn-active", "nav-btn");
            btn.getStyleClass().add(btn == activeBtn ? "nav-btn-active" : "nav-btn");
        }
    }

    private VBox createPlaceholderModule(String moduleName, String expectedPath, String owner) {
        VBox box = new VBox(12);
        box.setAlignment(Pos.CENTER);
        box.getStyleClass().add("card");
        box.setMaxWidth(560);
        box.setMaxHeight(280);

        Label icon = new Label("🧩");
        icon.setStyle("-fx-font-size: 42px;");

        Label heading = new Label("Khu vực tích hợp: " + moduleName);
        heading.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");

        Label desc = new Label("Phụ trách: " + owner +
                "\nChỉ cần đặt file FXML tại: " + expectedPath +
                "\n(Có thể copy khuôn mẫu từ file ModuleTemplateView.fxml)" +
                "\nHệ thống điều hướng sẽ tự động hiển thị tại đây.");
        desc.setStyle("-fx-font-size: 13px; -fx-text-fill: #64748B; -fx-text-alignment: center; -fx-line-spacing: 3px;");
        desc.setWrapText(true);

        box.getChildren().addAll(icon, heading, desc);
        return box;
    }

    @FXML
    private void handleLogout() {
        try {
            setSignedInUser(null);
            LibraryApplication.showLoginScreen();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
