package org.example.quanliphieumuon.controller;

import org.example.quanliphieumuon.dao.MuonTraDAO;
import org.example.quanliphieumuon.model.MuonTraItem;
import com.library.util.DatabaseTaskRunner;
import javafx.animation.PauseTransition;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;

import java.time.LocalDate;
import java.util.List;
import javafx.util.Duration;

public class MuonTraController {

    @FXML private ComboBox<String> cbDocGia;
    @FXML private ComboBox<String> cbSach;
    @FXML private ListView<String> lvGioSach;
    @FXML private TableColumn<MuonTraItem, String> colSoDienThoai;
    @FXML private TableColumn<MuonTraItem, String> colCccd;
    @FXML private TableColumn<MuonTraItem, String> colMaSach;
    @FXML private TableColumn<MuonTraItem, Boolean> colDaTra;
    @FXML private Spinner<Integer> spSoLuong;
    @FXML private TextField txtTenDocGia;
    @FXML private TextField txtSoDienThoai;
    @FXML private TextField txtCCCD;
    @FXML private DatePicker dpNgayMuon;
    @FXML private DatePicker dpHanTra;

    @FXML private TextField txtTimKiem;
    @FXML private CheckBox chkChiQuaHan;
    @FXML private TableView<MuonTraItem> tblMuonTra;
    @FXML private TableColumn<MuonTraItem, String> colMaPhieu;
    @FXML private TableColumn<MuonTraItem, String> colMaDocGia;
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
    private final java.util.LinkedHashMap<Long, Integer> gioSach = new java.util.LinkedHashMap<>();

    @FXML
    public void initialize() {
        cbDocGia.setEditable(true);
        cbSach.setEditable(true);
        spSoLuong.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 20, 1));
        dpNgayMuon.setValue(LocalDate.now());
        dpHanTra.setValue(LocalDate.now().plusDays(7));

        colMaPhieu.setCellValueFactory(new PropertyValueFactory<>("maPhieu"));
        colMaDocGia.setCellValueFactory(new PropertyValueFactory<>("maDocGia"));
        colDocGia.setCellValueFactory(new PropertyValueFactory<>("tenDocGia"));
        colSoDienThoai.setCellValueFactory(new PropertyValueFactory<>("soDienThoai"));
        colCccd.setCellValueFactory(new PropertyValueFactory<>("cccd"));
        colMaSach.setCellValueFactory(new PropertyValueFactory<>("maSach"));
        colDaTra.setCellValueFactory(cell -> new javafx.beans.property.SimpleBooleanProperty(cell.getValue().isReturned()));
        colDaTra.setCellFactory(column -> new TableCell<>() {
            private final CheckBox check = new CheckBox();

            {
                check.getStyleClass().add("return-state-checkbox");
                check.setStyle("-fx-font-size: 14px;");
                check.setOnAction(event -> {
                    int rowIndex = getIndex();
                    if (rowIndex < 0 || rowIndex >= getTableView().getItems().size()) return;
                    MuonTraItem item = getTableView().getItems().get(rowIndex);
                    boolean requestedState = check.isSelected();
                    String result = dao.capNhatTrangThaiTraSach(
                            item.getTicketKey(), requestedState);
                    if (!"OK".equals(result)) {
                        check.setSelected(!requestedState);
                        showAlert(Alert.AlertType.ERROR, "Không thể cập nhật trạng thái trả sách", result);
                    } else {
                        loadDuLieu();
                    }
                });
            }

            @Override
            protected void updateItem(Boolean returned, boolean empty) {
                super.updateItem(returned, empty);
                if (empty || returned == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                check.setSelected(returned);
                check.setDisable(false);
                check.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("returned"), returned);
                setGraphic(check);
                setText(null);
            }
        });
        colTenSach.setCellValueFactory(new PropertyValueFactory<>("tenSach"));
        colSoLuong.setCellValueFactory(new PropertyValueFactory<>("soLuong"));
        colNgayMuon.setCellValueFactory(new PropertyValueFactory<>("ngayMuon"));
        colHanTra.setCellValueFactory(new PropertyValueFactory<>("hanTra"));
        colTrangThai.setCellValueFactory(new PropertyValueFactory<>("trangThai"));
        colQuaHan.setCellValueFactory(new PropertyValueFactory<>("soNgayQuaHan"));

        readableCell(colMaPhieu);
        readableCell(colMaDocGia);
        readableCell(colDocGia);
        readableCell(colSoDienThoai);
        readableCell(colCccd);
        readableCell(colMaSach);
        readableCell(colTenSach);
        readableCell(colSoLuong);
        readableCell(colNgayMuon);
        readableCell(colHanTra);
        readableCell(colTrangThai);
        readableCell(colQuaHan);

        // Keep real column widths and allow horizontal scrolling instead of squeezing text into ellipses.
        colMaDocGia.setPrefWidth(145);
        colDocGia.setPrefWidth(220);
        colSoDienThoai.setPrefWidth(160);
        colCccd.setPrefWidth(160);
        colMaSach.setPrefWidth(115);
        colTenSach.setPrefWidth(250);
        colSoLuong.setPrefWidth(75);
        colNgayMuon.setPrefWidth(140);
        colHanTra.setPrefWidth(140);
        colTrangThai.setPrefWidth(155);
        colQuaHan.setPrefWidth(150);
        colDaTra.setPrefWidth(95);
        tblMuonTra.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        tblMuonTra.setFixedCellSize(-1);

        tblMuonTra.setRowFactory(tv -> new TableRow<>() {
            {
                setMinHeight(46);
                setPrefHeight(-1);
            }
            @Override
            protected void updateItem(MuonTraItem item, boolean empty) {
                super.updateItem(item, empty);
                if (item == null || empty) {
                    setStyle("");
                } else if (!item.isReturned() && item.getSoNgayQuaHan() > 0) {
                    setStyle("-fx-background-color: #fadbd8;");
                } else {
                    setStyle("");
                }
            }
        });

        com.library.util.TablePresentation.fitRows(tblMuonTra,colMaPhieu,colMaDocGia,colDocGia,colSoDienThoai,colCccd,colMaSach,colTenSach,colSoLuong,colNgayMuon,colHanTra,colTrangThai,colQuaHan);
        searchDelay.setOnFinished(event -> loadDuLieu());
        txtTimKiem.textProperty().addListener((observable, oldValue, newValue) -> searchDelay.playFromStart());
        chkChiQuaHan.selectedProperty().addListener((observable, oldValue, newValue) -> loadDuLieu());
        loadDuLieu();
    }

    private <T> void readableCell(TableColumn<MuonTraItem,T> column){com.library.util.TablePresentation.wrap(column);}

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

    private String resolveTypedChoice(ComboBox<String> combo) {
        String typed = combo.isEditable() ? combo.getEditor().getText() : combo.getValue();
        if (typed == null || typed.isBlank()) return null;
        String query = typed.trim();
        for (String item : combo.getItems()) {
            if (item.equalsIgnoreCase(query)) return item;
            String[] parts = item.split(" - ", 2);
            if (parts.length == 2 && (parts[0].equalsIgnoreCase(query)
                    || parts[1].replaceAll("\\s*\\(Còn:.*$", "").equalsIgnoreCase(query))) {
                return item;
            }
        }
        List<String> matches = combo.getItems().stream()
                .filter(item -> item.toLowerCase().contains(query.toLowerCase())).toList();
        return matches.size() == 1 ? matches.get(0) : null;
    }

    @FXML
    private void handleThemSachVaoPhieu() {
        String selected = resolveTypedChoice(cbSach);
        if (selected == null) { showAlert(Alert.AlertType.WARNING, "Chưa chọn sách", "Chọn một đầu sách hợp lệ trước."); return; }
        long bookId = Long.parseLong(selected.split(" - ")[0].trim());
        int quantity = spSoLuong.getValue();
        gioSach.merge(bookId, quantity, Integer::sum);
        lvGioSach.getItems().setAll(gioSach.entrySet().stream().map(e -> {
            String name = cbSach.getItems().stream().filter(x -> x.startsWith(e.getKey() + " - ")).findFirst().orElse("Mã " + e.getKey());
            return name + " | Số lượng mượn: " + e.getValue();
        }).toList());
        cbSach.getSelectionModel().clearSelection(); cbSach.getEditor().clear(); spSoLuong.getValueFactory().setValue(1);
    }

    @FXML
    private void handleXoaSachKhoiPhieu() {
        String selected = lvGioSach.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        String id = selected.split(" - ")[0].trim();
        try { gioSach.remove(Long.parseLong(id)); } catch (Exception ignored) { }
        lvGioSach.getItems().remove(selected);
        lvGioSach.getItems().setAll(gioSach.entrySet().stream().map(e -> {
            String name = cbSach.getItems().stream().filter(x -> x.startsWith(e.getKey() + " - ")).findFirst().orElse("Mã " + e.getKey());
            return name + " | Số lượng mượn: " + e.getValue();
        }).toList());
    }

    @FXML
    private void handleLapPhieuMuon() {
        String docGiaSelected = resolveTypedChoice(cbDocGia);
        LocalDate ngayMuon = dpNgayMuon.getValue(); LocalDate hanTra = dpHanTra.getValue();
        boolean hasSelectedReader = docGiaSelected != null;
        boolean hasWalkInDetails = txtTenDocGia.getText() != null && !txtTenDocGia.getText().isBlank()
                && txtSoDienThoai.getText() != null && !txtSoDienThoai.getText().isBlank();
        if ((!hasSelectedReader && !hasWalkInDetails) || ngayMuon == null || hanTra == null || gioSach.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Thiếu thông tin", "Chọn độc giả đã đăng ký hoặc nhập họ tên và số điện thoại, sau đó thêm sách vào phiếu."); return;
        }
        if (hanTra.isBefore(ngayMuon)) { showAlert(Alert.AlertType.WARNING, "Ngày không hợp lệ", "Hạn trả không được nhỏ hơn ngày mượn!"); return; }
        String readerId = docGiaSelected == null ? "" : docGiaSelected.split(" - ")[0].trim();
        String result = dao.lapPhieuMuon(readerId, txtTenDocGia.getText(), txtSoDienThoai.getText(), txtCCCD.getText(),
                new java.util.LinkedHashMap<>(gioSach), ngayMuon, hanTra);
        if ("OK".equals(result)) {
            showAlert(Alert.AlertType.INFORMATION, "Thành công", "Đã lập phiếu mượn gồm " + gioSach.size() + " đầu sách.");
            gioSach.clear(); lvGioSach.getItems().clear(); txtTenDocGia.clear(); txtSoDienThoai.clear(); txtCCCD.clear(); loadDuLieu();
        } else showAlert(Alert.AlertType.ERROR, "Không thể lập phiếu", result);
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
        gioSach.clear(); lvGioSach.getItems().clear();
        loadDuLieu();
    }

    @FXML
    private void handleXoaHoSoDaTra() {
        MuonTraItem selected = tblMuonTra.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.INFORMATION, "Chưa chọn độc giả", "Hãy chọn một dòng mượn-trả của độc giả cần xóa.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Xác nhận xóa hồ sơ");
        confirm.setHeaderText("Xóa hồ sơ " + selected.getTenDocGia() + " (" + selected.getMaDocGia() + ")?");
        confirm.setContentText("Chỉ thực hiện được nếu tất cả sách của độc giả đã được trả. Lịch sử mượn và hồ sơ độc giả sẽ bị xóa.");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        String result = dao.xoaDocGiaNeuDaTraHet(selected.getMaDocGia());
        if (!"OK".equals(result)) {
            showAlert(Alert.AlertType.ERROR, "Không thể xóa hồ sơ", result);
            return;
        }
        showAlert(Alert.AlertType.INFORMATION, "Đã xóa", "Đã xóa hồ sơ độc giả và toàn bộ lịch sử mượn đã trả.");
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
