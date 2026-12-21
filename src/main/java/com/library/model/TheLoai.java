package com.library.model;

import java.time.LocalDateTime;

public class TheLoai {
    private int maTheLoai;
    private String tenTheLoai;
    private String moTa;
    private boolean trangThai; // true: Đang sử dụng, false: Ngừng sử dụng
    private LocalDateTime ngayTao;
    private String maSach="";
    public String getMaSach(){return maSach;}
    public void setMaSach(String value){maSach=value;}
    private int soLuongSach;   // Trường phụ để hiển thị thống kê trên bảng

    public TheLoai() {
        this.trangThai = true;
    }

    public TheLoai(int maTheLoai, String tenTheLoai, String moTa, boolean trangThai) {
        this.maTheLoai = maTheLoai;
        this.tenTheLoai = tenTheLoai;
        this.moTa = moTa;
        this.trangThai = trangThai;
    }

    public int getMaTheLoai() {
        return maTheLoai;
    }

    public void setMaTheLoai(int maTheLoai) {
        this.maTheLoai = maTheLoai;
    }

    public String getTenTheLoai() {
        return tenTheLoai;
    }

    public void setTenTheLoai(String tenTheLoai) {
        this.tenTheLoai = tenTheLoai;
    }

    public String getMoTa() {
        return moTa;
    }

    public void setMoTa(String moTa) {
        this.moTa = moTa;
    }

    public boolean isTrangThai() {
        return trangThai;
    }

    public void setTrangThai(boolean trangThai) {
        this.trangThai = trangThai;
    }

    public LocalDateTime getNgayTao() {
        return ngayTao;
    }

    public void setNgayTao(LocalDateTime ngayTao) {
        this.ngayTao = ngayTao;
    }

    public int getSoLuongSach() {
        return soLuongSach;
    }

    public void setSoLuongSach(int soLuongSach) {
        this.soLuongSach = soLuongSach;
    }

    public String getTrangThaiText() {
        return trangThai ? "Đang sử dụng" : "Ngừng sử dụng";
    }

    @Override
    public String toString() {
        return tenTheLoai; // Hiển thị trực tiếp trong ComboBox JavaFX
    }
}
