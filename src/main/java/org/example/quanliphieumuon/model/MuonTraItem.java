package org.example.quanliphieumuon.model;

import java.time.LocalDate;

public class MuonTraItem {
    private int maPhieu;
    private String maDocGia;
    private String tenDocGia;
    private String maSach;
    private String tenSach;
    private int soLuong;
    private LocalDate ngayMuon;
    private LocalDate hanTra;
    private LocalDate ngayTraThucTe;
    private String trangThai;
    private long soNgayQuaHan;

    public MuonTraItem(int maPhieu, String maDocGia, String tenDocGia, String maSach, String tenSach,
                       int soLuong, LocalDate ngayMuon, LocalDate hanTra, LocalDate ngayTraThucTe,
                       String trangThai, long soNgayQuaHan) {
        this.maPhieu = maPhieu;
        this.maDocGia = maDocGia;
        this.tenDocGia = tenDocGia;
        this.maSach = maSach;
        this.tenSach = tenSach;
        this.soLuong = soLuong;
        this.ngayMuon = ngayMuon;
        this.hanTra = hanTra;
        this.ngayTraThucTe = ngayTraThucTe;
        this.trangThai = trangThai;
        this.soNgayQuaHan = soNgayQuaHan;
    }

    public int getMaPhieu() { return maPhieu; }
    public String getMaDocGia() { return maDocGia; }
    public String getTenDocGia() { return tenDocGia; }
    public String getMaSach() { return maSach; }
    public String getTenSach() { return tenSach; }
    public int getSoLuong() { return soLuong; }
    public LocalDate getNgayMuon() { return ngayMuon; }
    public LocalDate getHanTra() { return hanTra; }
    public LocalDate getNgayTraThucTe() { return ngayTraThucTe; }
    public String getTrangThai() { return trangThai; }
    public long getSoNgayQuaHan() { return soNgayQuaHan; }
}