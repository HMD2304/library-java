package org.example.quanliphieumuon.controller;

import org.example.quanliphieumuon.dao.MuonTraDAO;
import org.example.quanliphieumuon.model.MuonTraItem;
import com.library.util.DatabaseTaskRunner;
import javafx.animation.PauseTransition;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.time.LocalDate;
import java.util.List;
import javafx.util.Duration;

public class MuonTraController {

    @FXML private ComboBox<String> cbDocGia;
    @FXML private ComboBox<String> cbSach;
    @FXML private Spinner<Integer> spSoLuong;
    @FXML private DatePicker dpNgayMuon;
    @FXML private DatePicker dpHanTra;

    @FXML private TextField txtTimKiem;
    @FXML private CheckBox chkChiQuaHan;
    @FXML private TableView<MuonTraItem> tblMuonTra;
    @FXML private TableColumn<MuonTraItem, Integer> colMaPhieu;
    @FXML private TableColumn<MuonTraItem, String> colDocGia;
    @FXML private TableColumn<MuonTraItem, String> colTenSach;
    @FXML private TableColumn<MuonTraItem, Integer> colSoLuong;
    @FXML private TableColumn<MuonTraItem, LocalDate> colNgayMuon;
    @FXML private TableColumn<MuonTraItem, LocalDate> colHanTra;
    @FXML private TableColumn<MuonTraItem, String> colTrangThai;
    @FXML private TableColumn<MuonTraItem, Long> colQuaHan;

    private final MuonTraDAO dao = new MuonTraDAO();
    private final PauseTransition searchDelay = new PauseTransition(Duration.millis(280));
    private long requestNumber;

    @FXML
    public void initialize() {
        spSoLuong.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 20, 1));
        dpNgayMuon.setValue(LocalDate.now());
        dpHanTra.setValue(LocalDate.now().plusDays(7));

        colMaPhieu.setCellValueFactory(new PropertyValueFactory<>("maPhieu"));
        colDocGia.setCellValueFactory(new PropertyValueFactory<>("tenDocGia"));
        colTenSach.setCellValueFactory(new PropertyValueFactory<>("tenSach"));
        colSoLuong.setCellValueFactory(new PropertyValueFactory<>("soLuong"));
        colNgayMuon.setCellValueFactory(new PropertyValueFactory<>("ngayMuon"));
        colHanTra.setCellValueFactory(new PropertyValueFactory<>("hanTra"));
        colTrangThai.setCellValueFactory(new PropertyValueFactory<>("trangThai"));
        colQuaHan.setCellValueFactory(new PropertyValueFactory<>("soNgayQuaHan"));
        tblMuonTra.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        tblMuonTra.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(MuonTraItem item, boolean empty) {
                super.updateItem(item, empty);
                if (item == null || empty) {
                    setStyle("");
                } else if ("Đang mượn".equals(item.getTrangThai()) && item.getSoNgayQuaHan() > 0) {
                    setStyle("-fx-background-color: #fadbd8;");
                } else {
                    setStyle("");
                }
            }
        });

        searchDelay.setOnFinished(event -> loadDuLieu());
        txtTimKiem.textProperty().addListener((observable, oldValue, newValue) -> searchDelay.playFromStart());
        chkChiQuaHan.selectedProperty().addListener((observable, oldValue, newValue) -> loadDuLieu());
        loadDuLieu();
    }

    private void loadDuLieu() {
        boolean overdue = chkChiQuaHan.isSelected();
        String keyword = txtTimKiem.getText();
        long request = ++requestNumber;
        DatabaseTaskRunner.submit(() -> {
            MuonTraDAO loader = new MuonTraDAO();
            List<String> readers = loader.getDanhSachDocGiaHoatDong();
            List<String> books = loader.getDanhSachSach();
            List<MuonTraItem> loans = loader.getDanhSachMuonTra(overdue, keyword);
            return new LoanLoad(readers, books, loans, loader.getLoiCuoi());
        }, result -> {
            if (request != requestNumber) return;
            cbDocGia.setItems(FXCollections.observableArrayList(result.readers()));
            cbSach.setItems(FXCollections.observableArrayList(result.books()));
            tblMuonTra.setItems(FXCollections.observableArrayList(result.loans()));
            if (result.error() != null && !result.error().isBlank())
                showAlert(Alert.AlertType.ERROR, "Lỗi tải dữ liệu", result.error());
        }, error -> {
            if (request == requestNumber) showAlert(Alert.AlertType.ERROR, "Lỗi tải dữ liệu", error.getMessage());
        });
    }

    private record LoanLoad(List<String> readers, List<String> books, List<MuonTraItem> loans, String error) { }

    @FXML
    private void handleLapPhieuMuon() {
        String docGiaSelected = cbDocGia.getValue();
        String sachSelected = cbSach.getValue();
        LocalDate ngayMuon = dpNgayMuon.getValue();
        LocalDate hanTra = dpHanTra.getValue();
        int soLuong = spSoLuong.getValue();

        if (docGiaSelected == null || sachSelected == null || ngayMuon == null || hanTra == null) {
            showAlert(Alert.AlertType.WARNING, "Thiếu thông tin", "Vui lòng chọn đầy đủ độc giả, sách và ngày mượn/trả!");
            return;
        }
        if (hanTra.isBefore(ngayMuon)) {
            showAlert(Alert.AlertType.WARNING, "Ngày không hợp lệ", "Hạn trả không được nhỏ hơn ngày mượn!");
            return;
        }

        String maDocGia = docGiaSelected.split(" - ")[0].trim();
        String maSach = sachSelected.split(" - ")[0].trim();

        String ketQua = dao.lapPhieuMuon(maDocGia, maSach, soLuong, ngayMuon, hanTra);
        if ("OK".equals(ketQua)) {
            showAlert(Alert.AlertType.INFORMATION, "Thành công", "Đã lập phiếu mượn và cập nhật tồn kho sách!");
            loadDuLieu();
        } else {
            showAlert(Alert.AlertType.ERROR, "Không thể lập phiếu", ketQua);
        }
    }

    @FXML
    private void handleTraSach() {
        MuonTraItem selected = tblMuonTra.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Chưa chọn phiếu", "Vui lòng chọn một dòng trên bảng để trả sách!");
            return;
        }
        if ("Đã trả".equals(selected.getTrangThai())) {
            showAlert(Alert.AlertType.INFORMATION, "Thông báo", "Phiếu mượn này đã được trả trước đó!");
            return;
        }

        String thongBao = "Xác nhận trả sách: " + selected.getTenSach() + " (SL: " + selected.getSoLuong() + ")?";
        if (selected.getSoNgayQuaHan() > 0) {
            long tienPhat = selected.getSoNgayQuaHan() * 5000L;
            thongBao += "\n\nCẢNH BÁO: Sách đã quá hạn " + selected.getSoNgayQuaHan()
                    + " ngày! Tiền phạt dự kiến: " + tienPhat + " VNĐ.";
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, thongBao, ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Xác nhận trả sách");
        if (confirm.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
            String ketQua = dao.traSach(selected.getMaPhieu(), selected.getMaSach(), selected.getSoLuong());
            if ("OK".equals(ketQua)) {
                showAlert(Alert.AlertType.INFORMATION, "Thành công", "Đã trả sách và cộng lại số lượng vào kho!");
                loadDuLieu();
            } else {
                showAlert(Alert.AlertType.ERROR, "Lỗi", ketQua);
            }
        }
    }

    @FXML
    private void handleTimKiem() {
        loadDuLieu();
    }

    @FXML
    private void handleLocQuaHan() {
        loadDuLieu();
    }

    @FXML
    private void handleLamMoi() {
        txtTimKiem.clear();
        chkChiQuaHan.setSelected(false);
        loadDuLieu();
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
