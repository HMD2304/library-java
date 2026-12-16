package com.library.controller;

import com.thuvien.DocGia;
import com.thuvien.DuLieuDocGia;
import com.library.util.DatabaseTaskRunner;
import javafx.animation.PauseTransition;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.util.Duration;

import java.util.Optional;

public class ReaderController {
    @FXML private TextField txtSearch;
    @FXML private TextField txtCardNumber;
    @FXML private TextField txtFullName;
    @FXML private TextField txtBirthDate;
    @FXML private TextField txtPhone;
    @FXML private TextField txtEmail;
    @FXML private ComboBox<String> cbStatus;
    @FXML private TableView<DocGia> tblReaders;
    @FXML private TableColumn<DocGia, String> colCardNumber;
    @FXML private TableColumn<DocGia, String> colFullName;
    @FXML private TableColumn<DocGia, String> colBirthDate;
    @FXML private TableColumn<DocGia, String> colPhone;
    @FXML private TableColumn<DocGia, String> colEmail;
    @FXML private TableColumn<DocGia, String> colStatus;

    private final DuLieuDocGia data = new DuLieuDocGia();
    private DocGia selected;
    private final PauseTransition searchDelay = new PauseTransition(Duration.millis(280));
    private long requestNumber;

    @FXML
    private void initialize() {
        colCardNumber.setCellValueFactory(new PropertyValueFactory<>("maDocGia"));
        colFullName.setCellValueFactory(new PropertyValueFactory<>("hoTen"));
        colBirthDate.setCellValueFactory(new PropertyValueFactory<>("ngaySinh"));
        colPhone.setCellValueFactory(new PropertyValueFactory<>("soDienThoai"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("trangThai"));
        cbStatus.setItems(FXCollections.observableArrayList("Đang hoạt động", "Tạm khóa", "Hết hạn"));
        cbStatus.setValue("Đang hoạt động");
        tblReaders.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, reader) -> {
            if (reader != null) showReader(reader);
        });
        searchDelay.setOnFinished(event -> loadReaders());
        txtSearch.textProperty().addListener((observable, oldValue, newValue) -> searchDelay.playFromStart());
        loadReaders();
    }

    @FXML
    private void loadReaders() {
        String keyword = txtSearch == null ? "" : txtSearch.getText();
        long request = ++requestNumber;
        DatabaseTaskRunner.submit(() -> {
            DuLieuDocGia loader = new DuLieuDocGia();
            var readers = loader.layDanhSach(keyword);
            return new ReaderLoad(readers, loader.getLoiCuoi());
        }, result -> {
            if (request != requestNumber) return;
            tblReaders.setItems(result.readers());
            if (!result.error().isBlank()) showAlert(Alert.AlertType.ERROR, "Lỗi tải độc giả", result.error());
        }, error -> {
            if (request == requestNumber) showAlert(Alert.AlertType.ERROR, "Lỗi tải độc giả", error.getMessage());
        });
    }

    private record ReaderLoad(javafx.collections.ObservableList<DocGia> readers, String error) { }

    @FXML
    private void handleNew() {
        selected = null;
        tblReaders.getSelectionModel().clearSelection();
        txtCardNumber.setText(nextCardNumber());
        txtCardNumber.setEditable(true);
        txtFullName.clear();
        txtBirthDate.clear();
        txtPhone.clear();
        txtEmail.clear();
        cbStatus.setValue("Đang hoạt động");
        txtFullName.requestFocus();
    }

    @FXML
    private void handleSave() {
        String card = text(txtCardNumber);
        String fullName = text(txtFullName);
        if (card.isBlank() || fullName.isBlank()) {
            showAlert(Alert.AlertType.WARNING, "Thiếu thông tin", "Mã thẻ và họ tên độc giả là bắt buộc.");
            return;
        }
        DocGia reader = new DocGia(card, fullName, text(txtBirthDate), text(txtPhone), text(txtEmail), cbStatus.getValue());
        boolean success = selected == null ? data.themDocGia(reader) : data.capNhatDocGia(reader);
        if (!success) {
            showAlert(Alert.AlertType.ERROR, "Không lưu được độc giả", data.getLoiCuoi());
            return;
        }
        loadReaders();
        clearForm();
    }

    @FXML
    private void handleToggleStatus() {
        if (selected == null) {
            showAlert(Alert.AlertType.INFORMATION, "Chưa chọn độc giả", "Chọn một độc giả trước.");
            return;
        }
        cbStatus.setValue("Đang hoạt động".equals(selected.getTrangThai()) ? "Tạm khóa" : "Đang hoạt động");
        handleSave();
    }

    @FXML
    private void handleDelete() {
        if (selected == null) {
            showAlert(Alert.AlertType.INFORMATION, "Chưa chọn độc giả", "Chọn một độc giả trước.");
            return;
        }
        Optional<ButtonType> answer = new Alert(Alert.AlertType.CONFIRMATION,
                "Xóa thẻ " + selected.getMaDocGia() + "? Nếu đã có phiếu mượn, hãy khóa thẻ thay vì xóa.",
                ButtonType.OK, ButtonType.CANCEL).showAndWait();
        if (answer.orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        if (!data.xoaDocGia(selected.getMaDocGia())) {
            showAlert(Alert.AlertType.ERROR, "Không xóa được độc giả", data.getLoiCuoi());
            return;
        }
        loadReaders();
        clearForm();
    }

    private void showReader(DocGia reader) {
        selected = reader;
        txtCardNumber.setText(reader.getMaDocGia());
        txtCardNumber.setEditable(false);
        txtFullName.setText(reader.getHoTen());
        txtBirthDate.setText(reader.getNgaySinh());
        txtPhone.setText(reader.getSoDienThoai());
        txtEmail.setText(reader.getEmail());
        cbStatus.setValue(reader.getTrangThai());
    }

    private void clearForm() {
        selected = null;
        tblReaders.getSelectionModel().clearSelection();
        txtCardNumber.clear();
        txtCardNumber.setEditable(true);
        txtFullName.clear();
        txtBirthDate.clear();
        txtPhone.clear();
        txtEmail.clear();
        cbStatus.setValue("Đang hoạt động");
    }

    private String nextCardNumber() {
        int max = data.layDanhSach("").stream().map(DocGia::getMaDocGia)
                .filter(value -> value != null && value.matches("DG\\d+"))
                .mapToInt(value -> Integer.parseInt(value.substring(2))).max().orElse(0);
        return "DG" + String.format("%03d", max + 1);
    }

    private String text(TextField field) { return field.getText() == null ? "" : field.getText().trim(); }

    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message == null || message.isBlank() ? "Có lỗi xảy ra." : message);
        alert.showAndWait();
    }
}
