package com.library.controller;

import com.library.dao.SachDAO;
import com.library.dao.TheLoaiDAO;
import com.library.model.Sach;
import com.library.model.TheLoai;
import com.library.util.DatabaseTaskRunner;
import com.library.util.BookCoverPath;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.animation.PauseTransition;
import javafx.util.Duration;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;
import vn.library.model.AppUser;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import javafx.util.StringConverter;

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
    @FXML private TableColumn<Sach, String> colBiaSach;
    @FXML private TableColumn<Sach, String> colTenSach;
    @FXML private TableColumn<Sach, String> colTacGia;
    @FXML private TableColumn<Sach, String> colTheLoai;
    @FXML private TableColumn<Sach, Integer> colNamXB;
    @FXML private TableColumn<Sach, String> colSoLuong;
    @FXML private TableColumn<Sach, String> colViTriKe;
    @FXML private TableColumn<Sach, String> colTrangThai;

    // Form nhập liệu bên phải hoặc vùng chi tiết
    @FXML private TableColumn<Sach, String> colDangMuon;
    @FXML private TextField txtTenSach, txtTacGia, txtNhaXuatBan, txtNamXB, txtSoLuongTong, txtSoLuongCon, txtViTriKe;
    @FXML private TextArea txtMoTa;
    @FXML private ComboBox<TheLoai> cboTheLoai;
    @FXML private CheckBox chkDangSuDung;
    @FXML private Button btnLuu, btnNgungSuDung, btnXoaVinhVien;
    @FXML private Button btnChonAnh;
    @FXML private ImageView imgBiaSach;
    @FXML private Label lblTenFileAnh;

    private String selectedCoverPath;
    private boolean admin;

    private final SachDAO sachDAO = new SachDAO();
    private final TheLoaiDAO theLoaiDAO = new TheLoaiDAO();
    private final ObservableList<Sach> dsSach = FXCollections.observableArrayList();
    private Sach selectedSach = null;
    private final PauseTransition searchDelay = new PauseTransition(Duration.millis(280));
    private long bookRequest;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        admin = MainController.isAdmin();
        setupTableColumns();
        configurePermissions();
        setupFilters();
        cboTheLoai.setEditable(true);
        cboTheLoai.setConverter(new StringConverter<>() {
            @Override public String toString(TheLoai value) {
                return value == null ? "" : value.getTenTheLoai();
            }
            @Override public TheLoai fromString(String value) {
                if (value == null || value.isBlank()) return null;
                return cboTheLoai.getItems().stream()
                        .filter(item -> item.getTenTheLoai().equalsIgnoreCase(value.trim()))
                        .findFirst().orElse(null);
            }
        });
        loadCategories();
        loadBooks();
        handleLamMoiForm();

        tblSach.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                populateForm(newVal);
            }
        });
    }

    private void setupTableColumns() {
        colMaSach.setCellValueFactory(new PropertyValueFactory<>("maSach"));
        colBiaSach.setCellValueFactory(new PropertyValueFactory<>("coverPath"));
        colBiaSach.setCellFactory(column -> new TableCell<>() {
            private final ImageView cover = new ImageView();
            {
                cover.setFitWidth(42);
                cover.setFitHeight(56);
                cover.setPreserveRatio(true);
            }
            @Override protected void updateItem(String path, boolean empty) {
                super.updateItem(path, empty);
                Path resolved = empty ? null : BookCoverPath.resolve(path);
                if (resolved == null) {
                    setGraphic(null);
                } else {
                    try {
                        cover.setImage(new Image(resolved.toUri().toString(), 42, 56, true, true, true));
                        setGraphic(cover);
                    } catch (Exception ex) { setGraphic(null); }
                }
            }
        });
        colTenSach.setCellValueFactory(new PropertyValueFactory<>("tenSach"));
        colTacGia.setCellValueFactory(new PropertyValueFactory<>("tacGia"));
        colViTriKe.setCellValueFactory(new PropertyValueFactory<>("viTriKe"));
        colTheLoai.setCellValueFactory(new PropertyValueFactory<>("tenTheLoai"));
        colNamXB.setCellValueFactory(new PropertyValueFactory<>("namXuatBan"));
        colSoLuong.setCellValueFactory(cell -> {
            Sach s = cell.getValue();
            return new SimpleStringProperty(String.valueOf(s.getSoLuongCon()));
        });
        colDangMuon.setCellValueFactory(cell -> new SimpleStringProperty(String.valueOf(cell.getValue().getSoLuongTong() - cell.getValue().getSoLuongCon())));
        colTrangThai.setCellValueFactory(cell ->
            new SimpleStringProperty(cell.getValue().getTrangThaiText())
        );
        com.library.util.TablePresentation.wrap(colMaSach,colTenSach,colTacGia,colTheLoai,colNamXB,colSoLuong,colDangMuon,colViTriKe,colTrangThai);
        tblSach.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        com.library.util.TablePresentation.fitRows(tblSach,colMaSach,colTenSach,colTacGia,colTheLoai,colNamXB,colSoLuong,colDangMuon,colViTriKe,colTrangThai);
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
        selectedCoverPath = null;
        showCover(null);
        tblSach.getSelectionModel().clearSelection();
        txtTenSach.clear();
        txtTacGia.clear();
        txtNhaXuatBan.clear();
        txtNamXB.clear();
        txtSoLuongTong.setText("1");
        txtSoLuongCon.setText("1");
        txtViTriKe.clear();
        txtMoTa.clear();
        cboTheLoai.getSelectionModel().clearSelection();
        if (cboTheLoai.isEditable()) cboTheLoai.getEditor().clear();
        if (lblTenFileAnh != null) lblTenFileAnh.setText("Chưa chọn ảnh bìa");
        chkDangSuDung.setSelected(true);
        btnNgungSuDung.setDisable(true);
        btnXoaVinhVien.setDisable(true);
    }

    @FXML
    private void handleLuuSach() {
        if (!admin) return;
        try {
            Sach sach = validateAndBuildForm();
            sach.setCoverPath(selectedCoverPath);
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
        if (!admin || selectedSach == null) return;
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
        if (!admin || selectedSach == null) return;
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
        txtTenSach.setText(s.getTenSach());
        txtTacGia.setText(s.getTacGia());
        txtNhaXuatBan.setText(s.getNhaXuatBan());
        txtNamXB.setText(String.valueOf(s.getNamXuatBan()));
        txtSoLuongTong.setText(String.valueOf(s.getSoLuongTong()));
        txtSoLuongCon.setText(String.valueOf(s.getSoLuongCon()));
        txtViTriKe.setText(s.getViTriKe());
        txtMoTa.setText(s.getMoTa());
        selectedCoverPath = s.getCoverPath();
        showCover(selectedCoverPath);
        if (lblTenFileAnh != null) lblTenFileAnh.setText(selectedCoverPath == null || selectedCoverPath.isBlank() ? "Chưa có ảnh bìa" : Path.of(selectedCoverPath).getFileName().toString());
        chkDangSuDung.setSelected(s.isTrangThai());

        cboTheLoai.getItems().stream()
            .filter(tl -> tl.getMaTheLoai() == s.getMaTheLoai())
            .findFirst()
            .ifPresent(tl -> {
                cboTheLoai.setValue(tl);
                cboTheLoai.getEditor().setText(tl.getTenTheLoai());
            });

        btnNgungSuDung.setDisable(false);
        btnNgungSuDung.setText(s.isTrangThai() ? "Ngừng sử dụng" : "Khôi phục");
        btnXoaVinhVien.setDisable(false);
    }

    private void configurePermissions() {
        boolean readOnly = !admin;
        txtTenSach.setDisable(readOnly);
        txtTacGia.setDisable(readOnly);
        cboTheLoai.setDisable(readOnly);
        cboTheLoai.setEditable(admin);
        txtNhaXuatBan.setDisable(readOnly);
        txtNamXB.setDisable(readOnly);
        txtSoLuongTong.setDisable(readOnly);
        txtSoLuongCon.setDisable(readOnly);
        txtViTriKe.setDisable(readOnly);
        txtMoTa.setDisable(readOnly);
        chkDangSuDung.setDisable(readOnly);
        btnLuu.setDisable(readOnly);
        btnNgungSuDung.setVisible(admin);
        btnNgungSuDung.setManaged(admin);
        btnXoaVinhVien.setVisible(admin);
        btnXoaVinhVien.setManaged(admin);
        btnChonAnh.setDisable(readOnly);
        if (readOnly) lblTenFileAnh.setText("Chế độ xem sách");
    }

    @FXML
    private void handleChonAnhBia() {
        if (!admin) return;
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Chọn ảnh bìa sách");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                "Ảnh", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.webp"));
        File selected = chooser.showOpenDialog(btnChonAnh.getScene().getWindow());
        if (selected == null) return;
        try {
            String name = UUID.randomUUID() + "_" + selected.getName().replaceAll("[^a-zA-Z0-9._-]", "_");
            Path directory = Path.of("data", "book-covers");
            Files.createDirectories(directory);
            Path destination = directory.resolve(name);
            Files.copy(selected.toPath(), destination, StandardCopyOption.REPLACE_EXISTING);
            selectedCoverPath = BookCoverPath.storeRelative(destination);
            showCover(selectedCoverPath);
            lblTenFileAnh.setText(selected.getName());
        } catch (Exception ex) {
            showAlert(Alert.AlertType.ERROR, "Không chọn được ảnh", ex.getMessage());
        }
    }

    private void showCover(String path) {
        if (imgBiaSach == null) return;
        Path resolved = BookCoverPath.resolve(path);
        if (resolved == null) {
            imgBiaSach.setImage(null);
            return;
        }
        try {
            imgBiaSach.setImage(new Image(resolved.toUri().toString(), 120, 160, true, true));
        } catch (Exception ex) {
            imgBiaSach.setImage(null);
        }
    }

    private Sach validateAndBuildForm() {
        String ten = txtTenSach.getText() == null ? "" : txtTenSach.getText().trim();
        String tacGia = txtTacGia.getText() == null ? "" : txtTacGia.getText().trim();
        if (ten.isBlank()) {
            throw new IllegalArgumentException("Tên sách không được để trống.");
        }
        if (tacGia.isBlank()) tacGia = "Chưa cập nhật";

        // A typed category is accepted. Existing names are reused; new names are created automatically.
        String typedCategory = cboTheLoai.getEditor() == null ? "" : cboTheLoai.getEditor().getText();
        TheLoai tl = cboTheLoai.getValue();
        if ((tl == null || typedCategory != null && !typedCategory.isBlank()
                && !typedCategory.trim().equalsIgnoreCase(tl.getTenTheLoai()))) {
            try {
                tl = theLoaiDAO.findOrCreateByName(typedCategory);
                loadCategories();
            } catch (SQLException ex) {
                throw new IllegalArgumentException("Không tạo/đọc được thể loại: " + ex.getMessage());
            }
        }
        if (tl == null) {
            throw new IllegalArgumentException("Vui lòng chọn hoặc nhập tên thể loại.");
        }

        int namXB;
        try { namXB = Integer.parseInt(txtNamXB.getText().trim()); }
        catch (Exception ex) { throw new IllegalArgumentException("Năm xuất bản phải là số, ví dụ 2000."); }
        if (namXB < 0 || namXB > Year.now().getValue()) throw new IllegalArgumentException("Năm xuất bản không hợp lệ.");
        int tong = Math.max(0, parseOrDefault(txtSoLuongTong.getText(), 1));
        int con = Math.max(0, parseOrDefault(txtSoLuongCon.getText(), tong));
        if (con > tong) con = tong;

        return new Sach(
            0, ten, tacGia, tl.getMaTheLoai(),
            safeText(txtNhaXuatBan.getText()), namXB, tong, con,
            safeText(txtViTriKe.getText()), safeText(txtMoTa.getText()),
            chkDangSuDung.isSelected()
        );
    }

    private int parseOrDefault(String value, int fallback) {
        if (value == null || value.isBlank()) return fallback;
        try { return Integer.parseInt(value.trim()); }
        catch (NumberFormatException ignored) { return fallback; }
    }

    private String safeText(String value) {
        return value == null ? "" : value.trim();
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
