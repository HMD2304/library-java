package com.library.controller;

import com.thuvien.DocGia;
import com.thuvien.DuLieuDocGia;
import com.library.util.DatabaseTaskRunner;
import javafx.animation.PauseTransition;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.util.Duration;

public class ReaderController {
    @FXML private TextField txtSearch;
    @FXML private Label lblSelectedReader;
    @FXML private ComboBox<String> cbStatus;
    @FXML private TableView<DocGia> tblReaders;
    @FXML private TableColumn<DocGia, String> colTickets;
    @FXML private TableColumn<DocGia, String> colCardNumber;
    @FXML private TableColumn<DocGia, String> colFullName;
    @FXML private TableColumn<DocGia, String> colPhone;
    @FXML private TableColumn<DocGia, String> colCccd;
    @FXML private TableColumn<DocGia, Integer> colBorrowedCount;
    @FXML private TableColumn<DocGia, String> colStatus;

    private final DuLieuDocGia data = new DuLieuDocGia();
    private DocGia selected;
    private final PauseTransition searchDelay = new PauseTransition(Duration.millis(280));
    private long requestNumber;

    @FXML
    private void initialize() {
        colTickets.setCellValueFactory(new PropertyValueFactory<>("maPhieuDangMuon"));
        readableCell(colTickets);
        colCardNumber.setCellValueFactory(new PropertyValueFactory<>("maDocGia"));
        colFullName.setCellValueFactory(new PropertyValueFactory<>("hoTen"));
        colPhone.setCellValueFactory(new PropertyValueFactory<>("soDienThoai"));
        colCccd.setCellValueFactory(new PropertyValueFactory<>("cccd"));
        colBorrowedCount.setCellValueFactory(new PropertyValueFactory<>("soSachDangMuon"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("trangThai"));

        readableCell(colCardNumber);
        readableCell(colFullName);
        readableCell(colPhone);
        readableCell(colCccd);
        readableCell(colStatus);
        colBorrowedCount.setCellFactory(column -> new TableCell<>() {
            @Override protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.toString());
                setGraphic(null);
                setStyle("-fx-alignment: CENTER;");
            }
        });

        // Fixed, explicit widths keep each value directly beneath its own heading.
        colCardNumber.setPrefWidth(145);
        colFullName.setPrefWidth(260);
        colPhone.setPrefWidth(175);
        colCccd.setPrefWidth(175);
        colBorrowedCount.setPrefWidth(190);
        colStatus.setPrefWidth(175);
        tblReaders.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        tblReaders.setFixedCellSize(-1);
        tblReaders.setRowFactory(table -> {
            TableRow<DocGia> row = new TableRow<>();
            row.setMinHeight(46);
            row.setPrefHeight(-1);
            return row;
        });

        com.library.util.TablePresentation.fitRows(tblReaders,colCardNumber,colTickets,colFullName,colPhone,colCccd,colBorrowedCount,colStatus);
        cbStatus.setItems(FXCollections.observableArrayList(
                "Đang hoạt động", "Tạm khóa", "Ngưng hoạt động"));
        cbStatus.setDisable(true);

        tblReaders.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, reader) -> {
            selected = reader;
            if (reader == null) {
                lblSelectedReader.setText("Chọn một độc giả trong bảng để chỉnh sửa trạng thái.");
                cbStatus.setValue(null);
                cbStatus.setDisable(true);
            } else {
                lblSelectedReader.setText(reader.getHoTen() + " • " + reader.getMaDocGia()
                        + "\nSĐT: " + safe(reader.getSoDienThoai())
                        + "\nCCCD: " + safe(reader.getCccd())
                        + "\nSố sách đang mượn: " + reader.getSoSachDangMuon());
                cbStatus.setValue(reader.getTrangThai());
                cbStatus.setDisable(false);
            }
        });

        searchDelay.setOnFinished(event -> loadReaders());
        txtSearch.textProperty().addListener((observable, oldValue, newValue) -> searchDelay.playFromStart());
        loadReaders();
    }

    private <T> void readableCell(TableColumn<DocGia,T> column){com.library.util.TablePresentation.wrap(column);}

    @FXML
    private void loadReaders() {
        searchDelay.stop();
        String keyword = txtSearch == null ? "" : txtSearch.getText();
        long request = ++requestNumber;
        DatabaseTaskRunner.submit(() -> {
            DuLieuDocGia loader = new DuLieuDocGia();
            var readers = loader.layDanhSach(keyword);
            return new ReaderLoad(readers, loader.getLoiCuoi());
        }, result -> {
            if (request != requestNumber) return;
            tblReaders.setItems(result.readers());
            if (selected != null) {
                String selectedCard = selected.getMaDocGia();
                DocGia refreshed = result.readers().stream()
                        .filter(reader -> reader.getMaDocGia().equals(selectedCard))
                        .findFirst().orElse(null);
                if (refreshed != null) tblReaders.getSelectionModel().select(refreshed);
                else clearSelectedReader();
            }
            if (!result.error().isBlank()) showAlert(Alert.AlertType.ERROR, "Lỗi tải độc giả", result.error());
        }, error -> {
            if (request == requestNumber) showAlert(Alert.AlertType.ERROR, "Lỗi tải độc giả", error.getMessage());
        });
    }

    @FXML
    private void clearSearch() {
        txtSearch.clear();
        tblReaders.getSelectionModel().clearSelection();
        clearSelectedReader();
        loadReaders();
    }

    private void clearSelectedReader() {
        selected = null;
        lblSelectedReader.setText("Chọn một độc giả trong bảng để chỉnh sửa trạng thái.");
        cbStatus.setValue(null);
        cbStatus.setDisable(true);
    }

    private record ReaderLoad(javafx.collections.ObservableList<DocGia> readers, String error) { }

    @FXML
    private void handleSave() {
        if (selected == null) {
            showAlert(Alert.AlertType.INFORMATION, "Chưa chọn độc giả", "Hãy chọn một độc giả trong bảng trước.");
            return;
        }
        String status = cbStatus.getValue();
        if (status == null || status.isBlank()) {
            showAlert(Alert.AlertType.WARNING, "Chưa chọn trạng thái", "Hãy chọn trạng thái cần áp dụng.");
            return;
        }
        if (!data.capNhatTrangThai(selected.getMaDocGia(), status)) {
            showAlert(Alert.AlertType.ERROR, "Không cập nhật được trạng thái", data.getLoiCuoi());
            return;
        }
        showAlert(Alert.AlertType.INFORMATION, "Đã cập nhật", "Trạng thái độc giả đã được cập nhật.");
        loadReaders();
    }

    @FXML
    private void handleDeleteReader() {
        if (selected == null) {
            showAlert(Alert.AlertType.INFORMATION, "Chưa chọn độc giả", "Hãy chọn độc giả cần xóa.");
            return;
        }
        if (selected.getSoSachDangMuon() > 0) {
            showAlert(Alert.AlertType.WARNING, "Không thể xóa",
                    "Độc giả vẫn còn " + selected.getSoSachDangMuon() + " cuốn chưa trả. Hãy ghi nhận trả hết sách trước.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Xác nhận xóa hồ sơ");
        confirm.setHeaderText("Xóa độc giả " + selected.getHoTen() + " (" + selected.getMaDocGia() + ")?");
        confirm.setContentText("Toàn bộ lịch sử mượn đã trả và hồ sơ độc giả sẽ bị xóa khỏi hệ thống. Thao tác này không thể hoàn tác.");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;

        String card = selected.getMaDocGia();
        if (!data.xoaDocGiaNeuDaTraHet(card)) {
            showAlert(Alert.AlertType.ERROR, "Không xóa được độc giả", data.getLoiCuoi());
            return;
        }
        clearSelectedReader();
        showAlert(Alert.AlertType.INFORMATION, "Đã xóa", "Đã xóa hồ sơ độc giả và lịch sử mượn đã trả.");
        loadReaders();
    }

    private String safe(String value) {
        return value == null || value.isBlank() ? "Chưa cập nhật" : value;
    }

    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message == null || message.isBlank() ? "Có lỗi xảy ra." : message);
        alert.showAndWait();
    }
}
