package vn.library.ui;

import com.library.dao.SachDAO;
import com.library.util.BookCoverPath;
import com.library.model.Sach;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import vn.library.app.LibraryApplication;
import vn.library.model.AppUser;

import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class ReaderHomeController {
    private static AppUser signedInUser;

    @FXML private Label welcomeLabel;
    @FXML private Label messageLabel;
    @FXML private Label resultLabel;
    @FXML private TextField searchField;
    @FXML private FlowPane booksPane;

    private final SachDAO sachDAO = new SachDAO();
    private final ObservableList<Sach> books = FXCollections.observableArrayList();

    public static void setSignedInUser(AppUser user) { signedInUser = user; }

    @FXML
    private void initialize() {
        if (signedInUser != null) welcomeLabel.setText("Xin chào, " + signedInUser.fullName());
        loadBooks();
    }

    @FXML
    private void handleSearch() { loadBooks(); }

    @FXML
    private void handleClearSearch() {
        searchField.clear();
        loadBooks();
    }

    private void loadBooks() {
        messageLabel.setText("");
        String keyword = searchField.getText() == null ? "" : searchField.getText().trim();
        try {
            // Tìm theo mã sách, tên sách hoặc tác giả; tìm tác giả sẽ trả về toàn bộ sách khớp.
            List<Sach> found = sachDAO.searchAndFilter(keyword, null, true);
            books.setAll(found);
            booksPane.getChildren().clear();
            for (Sach book : books) booksPane.getChildren().add(createBookCard(book));
            resultLabel.setText(keyword.isBlank()
                    ? "Sách đang có tại thư viện"
                    : "Kết quả tìm kiếm (" + books.size() + " cuốn)");
            if (books.isEmpty()) messageLabel.setText("Không tìm thấy sách phù hợp. Hãy thử tên sách, tác giả hoặc mã sách khác.");
        } catch (SQLException exception) {
            messageLabel.setText("Không tải được danh sách sách. Hãy kiểm tra kết nối MySQL.");
            exception.printStackTrace();
        }
    }

    private VBox createBookCard(Sach book) {
        VBox card = new VBox(12);
        card.getStyleClass().add("book-card");
        card.setAlignment(Pos.TOP_CENTER);
        card.setPrefWidth(270);
        card.setMinWidth(245);
        card.setMaxWidth(300);
        card.setPadding(new Insets(16));

        StackPane coverHolder = new StackPane();
        coverHolder.getStyleClass().add("book-cover-holder");
        coverHolder.setPrefSize(220, 300);
        coverHolder.setMinHeight(280);
        coverHolder.setMaxWidth(Double.MAX_VALUE);

        ImageView cover = new ImageView();
        cover.setFitWidth(205);
        cover.setFitHeight(280);
        cover.setPreserveRatio(true);
        String path = book.getCoverPath();
        if (path != null && !path.isBlank()) {
            try {
                Image image;
                if (path.startsWith("http://") || path.startsWith("https://")) {
                    image = new Image(path, 205, 280, true, true, true);
                } else {
                    Path resolved = BookCoverPath.resolve(path);
                    image = resolved == null ? null
                            : new Image(resolved.toUri().toString(), 205, 280, true, true, true);
                }
                if (image != null && !image.isError()) cover.setImage(image);
            } catch (Exception ignored) { }
        }
        if (cover.getImage() == null) {
            Label placeholder = new Label("📚");
            placeholder.getStyleClass().add("book-cover-placeholder");
            coverHolder.getChildren().add(placeholder);
        } else {
            coverHolder.getChildren().add(cover);
        }

        Label title = new Label("Tên sách: " + safe(book.getTenSach()));
        title.getStyleClass().add("book-card-title");
        title.setWrapText(true);
        title.setMaxWidth(Double.MAX_VALUE);
        title.setAlignment(Pos.CENTER);

        Label author = new Label("Tác giả: " + safe(book.getTacGia()));
        author.getStyleClass().add("book-card-author");
        author.setWrapText(true);
        author.setMaxWidth(Double.MAX_VALUE);
        author.setAlignment(Pos.CENTER);

        Label year = new Label("Năm xuất bản: "
                + (book.getNamXuatBan() > 0 ? String.valueOf(book.getNamXuatBan()) : "Chưa cập nhật"));
        year.getStyleClass().add("book-card-author");
        year.setMaxWidth(Double.MAX_VALUE);
        year.setAlignment(Pos.CENTER);

        Button detailButton = new Button("THÔNG TIN");
        detailButton.getStyleClass().add("book-detail-button");
        detailButton.setMaxWidth(Double.MAX_VALUE);
        detailButton.setOnAction(event -> showBookDetails(book));

        card.getChildren().addAll(coverHolder, title, author, year, detailButton);
        return card;
    }

    private void showBookDetails(Sach book) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Thông tin sách");
        dialog.setHeaderText(book.getTenSach());
        ButtonType close = new ButtonType("Đóng", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().add(close);

        GridPane details = new GridPane();
        details.setHgap(18);
        details.setVgap(13);
        details.setPadding(new Insets(12, 20, 18, 20));
        details.addRow(0, detailLabel("Tên sách"), detailValue(book.getTenSach()));
        details.addRow(1, detailLabel("Tác giả"), detailValue(book.getTacGia()));
        details.addRow(2, detailLabel("Thể loại"), detailValue(book.getTenTheLoai()));
        details.addRow(3, detailLabel("Năm xuất bản"), detailValue(String.valueOf(book.getNamXuatBan())));
        details.addRow(4, detailLabel("Còn lại trên kệ"), detailValue(String.valueOf(book.getSoLuongCon())));
        details.addRow(5, detailLabel("Đang được mượn"), detailValue(String.valueOf(book.getSoLuongTong() - book.getSoLuongCon())));
        details.addRow(6, detailLabel("Vị trí kệ"), detailValue(book.getViTriKe()));
        details.addRow(7, detailLabel("Mã sách"), detailValue(String.valueOf(book.getMaSach())));
        dialog.getDialogPane().setContent(details);
        dialog.getDialogPane().setMinWidth(430);
        dialog.showAndWait();
    }

    private Label detailLabel(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-weight: bold; -fx-text-fill: #334155;");
        return label;
    }

    private Label detailValue(String text) {
        Label label = new Label(safe(text));
        label.setWrapText(true);
        label.setStyle("-fx-text-fill: #1e293b;");
        return label;
    }

    private String safe(String value) { return value == null || value.isBlank() ? "Chưa cập nhật" : value; }

    @FXML
    private void handleLogout() throws IOException {
        signedInUser = null;
        LibraryApplication.showLoginScreen();
    }
}
