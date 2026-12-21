package com.library.controller;

import com.library.dao.TheLoaiDAO;
import com.library.model.TheLoai;
import com.library.util.DatabaseTaskRunner;
import javafx.animation.PauseTransition;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.util.Duration;

import java.net.URL;
import java.sql.SQLException;
import java.util.Optional;
import java.util.ResourceBundle;

public class QuanLyTheLoaiController implements Initializable {

    @FXML private TextField txtTimTheLoai;
    @FXML private TableView<TheLoai> tblTheLoai;
    @FXML private TableColumn<TheLoai, String> colMaSach;
    @FXML private TableColumn<TheLoai, Integer> colMaTheLoai;
    @FXML private TableColumn<TheLoai, String> colTenTheLoai;
    @FXML private TableColumn<TheLoai, String> colMoTa;
    @FXML private TableColumn<TheLoai, Integer> colSoSach;
    @FXML private TableColumn<TheLoai, String> colTrangThai;

    @FXML private TextField txtTenTheLoai;
    @FXML private TextArea txtMoTaTheLoai;
    @FXML private CheckBox chkTrangThai;
    @FXML private Button btnNgungDung, btnXoaTheLoai;

    private final TheLoaiDAO theLoaiDAO = new TheLoaiDAO();
    private final ObservableList<TheLoai> dsTheLoai = FXCollections.observableArrayList();
    private TheLoai selected = null;
    private final PauseTransition searchDelay = new PauseTransition(Duration.millis(280));
    private long requestNumber;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        colMaSach.setCellValueFactory(new PropertyValueFactory<>("maSach"));
        colMaTheLoai.setCellValueFactory(new PropertyValueFactory<>("maTheLoai"));
        colTenTheLoai.setCellValueFactory(new PropertyValueFactory<>("tenTheLoai"));
        colMoTa.setCellValueFactory(new PropertyValueFactory<>("moTa"));
        colSoSach.setCellValueFactory(new PropertyValueFactory<>("soLuongSach"));
        colTrangThai.setCellValueFactory(cell ->
            new SimpleStringProperty(cell.getValue().getTrangThaiText())
        );

        com.library.util.TablePresentation.wrap(colMaSach,colMaTheLoai,colTenTheLoai,colMoTa,colSoSach,colTrangThai);
        tblTheLoai.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        com.library.util.TablePresentation.fitRows(tblTheLoai,colMaSach,colMaTheLoai,colTenTheLoai,colMoTa,colSoSach,colTrangThai);
        tblTheLoai.setItems(dsTheLoai);
        searchDelay.setOnFinished(event -> loadData());
        txtTimTheLoai.textProperty().addListener((obs, o, n) -> searchDelay.playFromStart());
        tblTheLoai.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (n != null) populateForm(n);
        });

        loadData();
    }

    @FXML
    public void loadData() {
        String keyword = txtTimTheLoai.getText();
        long request = ++requestNumber;
        DatabaseTaskRunner.submit(() -> theLoaiDAO.getAll(keyword, null), categories -> {
            if (request == requestNumber) dsTheLoai.setAll(categories);
        }, e -> {
            if (request == requestNumber) showAlert(Alert.AlertType.ERROR, "Lỗi tải thể loại", e.getMessage());
        });
    }

    @FXML
    private void handleLuu() {
        String ten = txtTenTheLoai.getText().trim();
        if (ten.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Thiếu thông tin", "Tên thể loại không được để trống.");
            return;
        }
        try {
            if (selected == null) {
                TheLoai tl = new TheLoai(0, ten, txtMoTaTheLoai.getText().trim(), chkTrangThai.isSelected());
                theLoaiDAO.insert(tl);
            } else {
                selected.setTenTheLoai(ten);
                selected.setMoTa(txtMoTaTheLoai.getText().trim());
                selected.setTrangThai(chkTrangThai.isSelected());
                theLoaiDAO.update(selected);
            }
            loadData();
            handleLamMoi();
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Lỗi lưu thể loại", e.getMessage());
        }
    }

    @FXML
    private void handleToggleTrangThai() {
        if (selected == null) return;
        try {
            theLoaiDAO.setTrangThai(selected.getMaTheLoai(), !selected.isTrangThai());
            loadData();
            handleLamMoi();
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Lỗi cập nhật", e.getMessage());
        }
    }

    @FXML
    private void handleXoa() {
        if (selected == null) return;
        Alert confirm = new Alert(
                Alert.AlertType.CONFIRMATION,
                "Xóa vĩnh viễn thể loại '" + selected.getTenTheLoai() + "'?",
                ButtonType.OK,
                ButtonType.CANCEL
        );
        confirm.setTitle("Xác nhận xóa");
        confirm.setHeaderText(null);

        Optional<ButtonType> res = confirm.showAndWait();
        if (res.isPresent() && res.get() == ButtonType.OK) {
            try {
                theLoaiDAO.deletePermanent(selected.getMaTheLoai());
                loadData();
                handleLamMoi();
            } catch (SQLException e) {
                showAlert(Alert.AlertType.ERROR, "Không thể xóa", e.getMessage());
            }
        }
    }

    @FXML
    private void handleLamMoi() {
        selected = null;
        tblTheLoai.getSelectionModel().clearSelection();
        txtTenTheLoai.clear();
        txtMoTaTheLoai.clear();
        chkTrangThai.setSelected(true);
        btnNgungDung.setDisable(true);
        btnXoaTheLoai.setDisable(true);
    }

    private void populateForm(TheLoai tl) {
        selected = tl;
        txtTenTheLoai.setText(tl.getTenTheLoai());
        txtMoTaTheLoai.setText(tl.getMoTa());
        chkTrangThai.setSelected(tl.isTrangThai());
        btnNgungDung.setDisable(false);
        btnNgungDung.setText(tl.isTrangThai() ? "Ngừng sử dụng" : "Kích hoạt lại");
        btnXoaTheLoai.setDisable(false);
    }

    private void showAlert(Alert.AlertType type, String title, String msg) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}
