package com.thuvien;

public class DocGia {
    private String maDocGia;
    private String hoTen;
    private String ngaySinh;
    private String soDienThoai;
    private String cccd;
    private String trangThai;
    private int soSachDangMuon;
    private String maPhieuDangMuon="";
    public String getMaPhieuDangMuon(){return maPhieuDangMuon;}
    public void setMaPhieuDangMuon(String value){maPhieuDangMuon=value;}

    public DocGia() {
    }

    public DocGia(String maDocGia, String hoTen, String ngaySinh,
                  String soDienThoai, String cccd, String trangThai) {
        this.maDocGia = maDocGia;
        this.hoTen = hoTen;
        this.ngaySinh = ngaySinh;
        this.soDienThoai = soDienThoai;
        this.cccd = cccd;
        this.trangThai = trangThai;
    }

    public DocGia(String maDocGia, String hoTen, String soDienThoai, String cccd,
                  String trangThai, int soSachDangMuon) {
        this.maDocGia = maDocGia;
        this.hoTen = hoTen;
        this.soDienThoai = soDienThoai;
        this.cccd = cccd;
        this.trangThai = trangThai;
        this.soSachDangMuon = soSachDangMuon;
    }

    public String getMaDocGia() {
        return maDocGia;
    }

    public void setMaDocGia(String maDocGia) {
        this.maDocGia = maDocGia;
    }

    public String getHoTen() {
        return hoTen;
    }

    public void setHoTen(String hoTen) {
        this.hoTen = hoTen;
    }

    public String getNgaySinh() {
        return ngaySinh;
    }

    public void setNgaySinh(String ngaySinh) {
        this.ngaySinh = ngaySinh;
    }

    public String getSoDienThoai() {
        return soDienThoai;
    }

    public void setSoDienThoai(String soDienThoai) {
        this.soDienThoai = soDienThoai;
    }

    public String getCccd() { return cccd; }

    public void setCccd(String cccd) { this.cccd = cccd; }

    public String getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(String trangThai) {
        this.trangThai = trangThai;
    }

    public int getSoSachDangMuon() { return soSachDangMuon; }
    public void setSoSachDangMuon(int soSachDangMuon) { this.soSachDangMuon = soSachDangMuon; }
}