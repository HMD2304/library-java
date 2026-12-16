package com.library.controller;

import com.library.dao.SachDAO;
import com.library.dao.TheLoaiDAO;
import com.library.model.Sach;
import com.library.model.TheLoai;
import com.library.util.DatabaseTaskRunner;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.animation.PauseTransition;
import javafx.util.Duration;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.net.URL;
import java.sql.SQLException;
import java.time.Year;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;

public class QuanLySachController implements Initializable {

    @FXML private TextField txtTimKiem;
    @FXML private ComboBox<TheLoai> cboLocTheLoai;
    @FXML private ComboBox<String> cboLocTrangThai;

    @FXML private TableView<Sach> tblSach;
    @FXML private TableColumn<Sach, Integer> colMaSach;
    @FXML private TableColumn<Sach, String> colIsbn;
    @FXML private TableColumn<Sach, String> colTenSach;
    @FXML private TableColumn<Sach, String> colTacGia;
    @FXML private TableColumn<Sach, String> colTheLoai;
    @FXML private TableColumn<Sach, Integer> colNamXB;
    @FXML private TableColumn<Sach, String> colSoLuong;
    @FXML private TableColumn<Sach, String> colTrangThai;

    // Form nhập liệu bên phải hoặc vùng chi tiết
    @FXML private TextField txtIsbn, txtTenSach, txtTacGia, txtNhaXuatBan, txtNamXB, txtSoLuongTong, txtSoLuongCon, txtViTriKe;
    @FXML private TextArea txtMoTa;
    @FXML private ComboBox<TheLoai> cboTheLoai;
    @FXML private CheckBox chkDangSuDung;
    @FXML private Button btnLuu, btnNgungSuDung, btnXoaVinhVien;

    private final SachDAO sachDAO = new SachDAO();
    private final TheLoaiDAO theLoaiDAO = new TheLoaiDAO();
    private final ObservableList<Sach> dsSach = FXCollections.observableArrayList();
    private Sach selectedSach = null;
    private final PauseTransition searchDelay = new PauseTransition(Duration.millis(280));
    private long bookRequest;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        setupTableColumns();
        setupFilters();
        loadCategories();
        loadBooks();

        tblSach.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                populateForm(newVal);
            }
        });
    }

    private void setupTableColumns() {
        colMaSach.setCellValueFactory(new PropertyValueFactory<>("maSach"));
        colIsbn.setCellValueFactory(new PropertyValueFactory<>("isbn"));
        colTenSach.setCellValueFactory(new PropertyValueFactory<>("tenSach"));
        colTacGia.setCellValueFactory(new PropertyValueFactory<>("tacGia"));
        colTheLoai.setCellValueFactory(new PropertyValueFactory<>("tenTheLoai"));
        colNamXB.setCellValueFactory(new PropertyValueFactory<>("namXuatBan"));
        colSoLuong.setCellValueFactory(cell -> {
            Sach s = cell.getValue();
            return new SimpleStringProperty(s.getSoLuongCon() + " / " + s.getSoLuongTong());
        });
        colTrangThai.setCellValueFactory(cell ->
            new SimpleStringProperty(cell.getValue().getTrangThaiText())
        );
        tblSach.setItems(dsSach);
    }

    private void setupFilters() {
        cboLocTrangThai.setItems(FXCollections.observableArrayList(
            "Tất cả trạng thái", "Đang sử dụng", "Ngừng sử dụng"
        ));
        cboLocTrangThai.getSelectionModel().selectFirst();

        searchDelay.setOnFinished(event -> loadBooks());
        txtTimKiem.textProperty().addListener((obs, o, n) -> searchDelay.playFromStart());
        cboLocTheLoai.setOnAction(e -> loadBooks());
        cboLocTrangThai.setOnAction(e -> loadBooks());
    }

    private void loadCategories() {
        DatabaseTaskRunner.submit(() -> List.of(theLoaiDAO.getAll(null, true), theLoaiDAO.getAll(null, null)), lists -> {
            cboTheLoai.setItems(FXCollections.observableArrayList(lists.get(0)));
            ObservableList<TheLoai> filterList = FXCollections.observableArrayList();
            filterList.add(new TheLoai(0, "Tất cả thể loại", "", true));
            filterList.addAll(lists.get(1));
            cboLocTheLoai.setItems(filterList);
            cboLocTheLoai.getSelectionModel().selectFirst();
        }, e -> showAlert(Alert.AlertType.ERROR, "Lỗi tải thể loại", e.getMessage()));
    }

    @FXML
    public void loadBooks() {
        String keyword = txtTimKiem.getText();
        TheLoai tl = cboLocTheLoai.getValue();
        Integer maTheLoai = (tl != null && tl.getMaTheLoai() > 0) ? tl.getMaTheLoai() : null;
        String statusFilter = cboLocTrangThai.getValue();
        Boolean trangThai = "Đang sử dụng".equals(statusFilter)
            ? Boolean.TRUE
            : ("Ngừng sử dụng".equals(statusFilter) ? Boolean.FALSE : null);
        long request = ++bookRequest;
        DatabaseTaskRunner.submit(() -> sachDAO.searchAndFilter(keyword, maTheLoai, trangThai), books -> {
            if (request == bookRequest) dsSach.setAll(books);
        }, e -> {
            if (request == bookRequest) showAlert(Alert.AlertType.ERROR, "Lỗi tải danh sách sách", e.getMessage());
        });
    }

    @FXML
    private void handleLamMoiForm() {
        selectedSach = null;
        tblSach.getSelectionModel().clearSelection();
        txtIsbn.clear();
        txtTenSach.clear();
        txtTacGia.clear();
        txtNhaXuatBan.clear();
        txtNamXB.clear();
        txtSoLuongTong.setText("1");
        txtSoLuongCon.setText("1");
        txtViTriKe.clear();
        txtMoTa.clear();
        cboTheLoai.getSelectionModel().clearSelection();
        chkDangSuDung.setSelected(true);
        btnNgungSuDung.setDisable(true);
        btnXoaVinhVien.setDisable(true);
    }

    @FXML
    private void handleLuuSach() {
        try {
            Sach sach = validateAndBuildForm();
            Integer excludeId = selectedSach == null ? null : selectedSach.getMaSach();
            if (sachDAO.existsByIsbn(sach.getIsbn(), excludeId)) {
                showAlert(Alert.AlertType.WARNING, "Trùng mã ISBN", "Mã ISBN này đã tồn tại trong thư viện.");
                return;
            }

            if (selectedSach == null) {
                sachDAO.insert(sach);
                showAlert(Alert.AlertType.INFORMATION, "Thành công", "Đã thêm sách mới: " + sach.getTenSach());
            } else {
                sach.setMaSach(selectedSach.getMaSach());
                sachDAO.update(sach);
                showAlert(Alert.AlertType.INFORMATION, "Thành công", "Đã cập nhật thông tin sách.");
            }
            loadBooks();
            handleLamMoiForm();
        } catch (IllegalArgumentException ex) {
            showAlert(Alert.AlertType.WARNING, "Dữ liệu chưa hợp lệ", ex.getMessage());
        } catch (SQLException ex) {
            showAlert(Alert.AlertType.ERROR, "Lỗi cơ sở dữ liệu", ex.getMessage());
        }
    }

    @FXML
    private void handleToggleTrangThai() {
        if (selectedSach == null) return;
        boolean nextState = !selectedSach.isTrangThai();
        String actionText = nextState ? "khôi phục lưu hành" : "ngừng sử dụng";

        Optional<ButtonType> confirm = showConfirm(
            "Xác nhận " + actionText,
                "Bạn có chắc muốn " + actionText + " cuốn sách \"" + selectedSach.getTenSach() + "\"?"
        );
        if (confirm.isPresent() && confirm.get() == ButtonType.OK) {
            try {
                sachDAO.setTrangThai(selectedSach.getMaSach(), nextState);
                loadBooks();
                handleLamMoiForm();
            } catch (SQLException e) {
                showAlert(Alert.AlertType.ERROR, "Lỗi cập nhật trạng thái", e.getMessage());
            }
        }
    }

    @FXML
    private void handleXoaVinhVien() {
        if (selectedSach == null) return;
        Optional<ButtonType> confirm = showConfirm(
            "Cảnh báo xóa vĩnh viễn",
            "Hành động này xóa hoàn toàn bản ghi khỏi MySQL. Nếu sách từng có phiếu mượn, hệ thống khuyến nghị chọn Ngừng sử dụng."
        );
        if (confirm.isPresent() && confirm.get() == ButtonType.OK) {
            try {
                sachDAO.deletePermanent(selectedSach.getMaSach());
                loadBooks();
                handleLamMoiForm();
            } catch (SQLException e) {
                showAlert(Alert.AlertType.ERROR, "Không thể xóa vĩnh viễn",
                    "Sách đang được tham chiếu ở phiếu mượn. Vui lòng dùng chức năng Ngừng sử dụng.");
            }
        }
    }

    private void populateForm(Sach s) {
        selectedSach = s;
        txtIsbn.setText(s.getIsbn());
        txtTenSach.setText(s.getTenSach());
        txtTacGia.setText(s.getTacGia());
        txtNhaXuatBan.setText(s.getNhaXuatBan());
        txtNamXB.setText(String.valueOf(s.getNamXuatBan()));
        txtSoLuongTong.setText(String.valueOf(s.getSoLuongTong()));
        txtSoLuongCon.setText(String.valueOf(s.getSoLuongCon()));
        txtViTriKe.setText(s.getViTriKe());
        txtMoTa.setText(s.getMoTa());
        chkDangSuDung.setSelected(s.isTrangThai());

        cboTheLoai.getItems().stream()
            .filter(tl -> tl.getMaTheLoai() == s.getMaTheLoai())
            .findFirst()
            .ifPresent(cboTheLoai::setValue);

        btnNgungSuDung.setDisable(false);
        btnNgungSuDung.setText(s.isTrangThai() ? "Ngừng sử dụng" : "Khôi phục");
        btnXoaVinhVien.setDisable(false);
    }

    private Sach validateAndBuildForm() {
        String isbn = txtIsbn.getText().trim();
        String ten = txtTenSach.getText().trim();
        String tacGia = txtTacGia.getText().trim();
        TheLoai tl = cboTheLoai.getValue();

        if (isbn.isEmpty() || ten.isEmpty() || tacGia.isEmpty() || tl == null) {
            throw new IllegalArgumentException("Vui lòng nhập đầy đủ ISBN, Tên sách, Tác giả và Thể loại.");
        }

        int namXB, tong, con;
        try {
            namXB = Integer.parseInt(txtNamXB.getText().trim());
            tong = Integer.parseInt(txtSoLuongTong.getText().trim());
            con = Integer.parseInt(txtSoLuongCon.getText().trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Năm xuất bản và số lượng phải là số nguyên.");
        }

        int currentYear = Year.now().getValue();
        if (namXB < 1900 || namXB > currentYear + 1) {
            throw new IllegalArgumentException("Năm xuất bản phải nằm trong khoảng 1900 - " + (currentYear + 1));
        }
        if (tong < 0 || con < 0 || con > tong) {
            throw new IllegalArgumentException("Số lượng còn lại phải >= 0 và <= Số lượng tổng.");
        }

        return new Sach(
            0, isbn, ten, tacGia, tl.getMaTheLoai(),
            txtNhaXuatBan.getText().trim(), namXB, tong, con,
            txtViTriKe.getText().trim(), txtMoTa.getText().trim(),
            chkDangSuDung.isSelected()
        );
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private Optional<ButtonType> showConfirm(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        return alert.showAndWait();
    }
}
