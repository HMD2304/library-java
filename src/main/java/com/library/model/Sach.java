package com.library.model;

import java.time.LocalDateTime;

public class Sach {
    private int maSach;
    private String isbn;
    private String tenSach;
    private String tacGia;
    private int maTheLoai;
    private String tenTheLoai; // Thuộc tính JOIN từ bảng the_loai
    private String nhaXuatBan;
    private int namXuatBan;
    private int soLuongTong;
    private int soLuongCon;
    private String viTriKe;
    private String moTa;
    private boolean trangThai; // true: Đang sử dụng, false: Ngừng sử dụng
    private LocalDateTime ngayCapNhat;

    public Sach() {
        this.trangThai = true;
    }

    public Sach(int maSach, String isbn, String tenSach, String tacGia, int maTheLoai,
                String nhaXuatBan, int namXuatBan, int soLuongTong, int soLuongCon,
                String viTriKe, String moTa, boolean trangThai) {
        this.maSach = maSach;
        this.isbn = isbn;
        this.tenSach = tenSach;
        this.tacGia = tacGia;
        this.maTheLoai = maTheLoai;
        this.nhaXuatBan = nhaXuatBan;
        this.namXuatBan = namXuatBan;
        this.soLuongTong = soLuongTong;
        this.soLuongCon = soLuongCon;
        this.viTriKe = viTriKe;
        this.moTa = moTa;
        this.trangThai = trangThai;
    }

    public int getMaSach() { return maSach; }
    public void setMaSach(int maSach) { this.maSach = maSach; }

    public String getIsbn() { return isbn; }
    public void setIsbn(String isbn) { this.isbn = isbn; }

    public String getTenSach() { return tenSach; }
    public void setTenSach(String tenSach) { this.tenSach = tenSach; }

    public String getTacGia() { return tacGia; }
    public void setTacGia(String tacGia) { this.tacGia = tacGia; }

    public int getMaTheLoai() { return maTheLoai; }
    public void setMaTheLoai(int maTheLoai) { this.maTheLoai = maTheLoai; }

    public String getTenTheLoai() { return tenTheLoai; }
    public void setTenTheLoai(String tenTheLoai) { this.tenTheLoai = tenTheLoai; }

    public String getNhaXuatBan() { return nhaXuatBan; }
    public void setNhaXuatBan(String nhaXuatBan) { this.nhaXuatBan = nhaXuatBan; }

    public int getNamXuatBan() { return namXuatBan; }
    public void setNamXuatBan(int namXuatBan) { this.namXuatBan = namXuatBan; }

    public int getSoLuongTong() { return soLuongTong; }
    public void setSoLuongTong(int soLuongTong) { this.soLuongTong = soLuongTong; }

    public int getSoLuongCon() { return soLuongCon; }
    public void setSoLuongCon(int soLuongCon) { this.soLuongCon = soLuongCon; }

    public String getViTriKe() { return viTriKe; }
    public void setViTriKe(String viTriKe) { this.viTriKe = viTriKe; }

    public String getMoTa() { return moTa; }
    public void setMoTa(String moTa) { this.moTa = moTa; }

    public boolean isTrangThai() { return trangThai; }
    public void setTrangThai(boolean trangThai) { this.trangThai = trangThai; }

    public LocalDateTime getNgayCapNhat() { return ngayCapNhat; }
    public void setNgayCapNhat(LocalDateTime ngayCapNhat) { this.ngayCapNhat = ngayCapNhat; }

    public String getTrangThaiText() {
        return trangThai ? "Đang sử dụng" : "Ngừng sử dụng";
    }
}
