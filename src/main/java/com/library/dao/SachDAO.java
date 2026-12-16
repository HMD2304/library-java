package com.library.dao;

import com.library.model.Sach;
import com.library.util.DBConnection; // Lớp kết nối JDBC do Thành viên 1 cung cấp

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SachDAO {

    public List<Sach> searchAndFilter(String keyword, Integer maTheLoai, Boolean trangThai) throws SQLException {
        List<Sach> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("""
            SELECT s.*, tl.ten_the_loai
            FROM sach s
            INNER JOIN the_loai tl ON s.ma_the_loai = tl.ma_the_loai
            WHERE 1=1
            """);

        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (CAST(s.ma_sach AS CHAR) LIKE ? OR s.isbn LIKE ? OR s.ten_sach LIKE ? OR s.tac_gia LIKE ?)");
        }
        if (maTheLoai != null && maTheLoai > 0) {
            sql.append(" AND s.ma_the_loai = ?");
        }
        if (trangThai != null) {
            sql.append(" AND s.trang_thai = ?");
        }
        sql.append(" ORDER BY s.ma_sach DESC");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            int idx = 1;
            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim() + "%";
                ps.setString(idx++, pattern);
                ps.setString(idx++, pattern);
                ps.setString(idx++, pattern);
                ps.setString(idx++, pattern);
            }
            if (maTheLoai != null && maTheLoai > 0) {
                ps.setInt(idx++, maTheLoai);
            }
            if (trangThai != null) {
                ps.setBoolean(idx, trangThai);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public boolean existsByIsbn(String isbn, Integer excludeMaSach) throws SQLException {
        String sql = excludeMaSach == null
            ? "SELECT 1 FROM sach WHERE isbn = ? LIMIT 1"
            : "SELECT 1 FROM sach WHERE isbn = ? AND ma_sach <> ? LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, isbn.trim());
            if (excludeMaSach != null) {
                ps.setInt(2, excludeMaSach);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean insert(Sach s) throws SQLException {
        String sql = """
            INSERT INTO sach (isbn, ten_sach, tac_gia, ma_the_loai, nha_xuat_ban,
                              nam_xuat_ban, so_luong_tong, so_luong_con, vi_tri_ke, mo_ta, trang_thai)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindStatement(ps, s);
            int rows = ps.executeUpdate();
            if (rows > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        s.setMaSach(keys.getInt(1));
                    }
                }
                return true;
            }
        }
        return false;
    }

    public boolean update(Sach s) throws SQLException {
        String sql = """
            UPDATE sach
            SET isbn = ?, ten_sach = ?, tac_gia = ?, ma_the_loai = ?, nha_xuat_ban = ?,
                nam_xuat_ban = ?, so_luong_tong = ?, so_luong_con = ?, vi_tri_ke = ?,
                mo_ta = ?, trang_thai = ?
            WHERE ma_sach = ?
            """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindStatement(ps, s);
            ps.setInt(12, s.getMaSach());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean setTrangThai(int maSach, boolean trangThai) throws SQLException {
        String sql = "UPDATE sach SET trang_thai = ? WHERE ma_sach = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, trangThai);
            ps.setInt(2, maSach);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean deletePermanent(int maSach) throws SQLException {
        String sql = "DELETE FROM sach WHERE ma_sach = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, maSach);
            return ps.executeUpdate() > 0;
        }
    }

    private void bindStatement(PreparedStatement ps, Sach s) throws SQLException {
        ps.setString(1, s.getIsbn().trim());
        ps.setString(2, s.getTenSach().trim());
        ps.setString(3, s.getTacGia().trim());
        ps.setInt(4, s.getMaTheLoai());
        ps.setString(5, s.getNhaXuatBan() == null ? "" : s.getNhaXuatBan().trim());
        ps.setInt(6, s.getNamXuatBan());
        ps.setInt(7, s.getSoLuongTong());
        ps.setInt(8, s.getSoLuongCon());
        ps.setString(9, s.getViTriKe() == null ? "" : s.getViTriKe().trim());
        ps.setString(10, s.getMoTa() == null ? "" : s.getMoTa().trim());
        ps.setBoolean(11, s.isTrangThai());
    }

    private Sach mapRow(ResultSet rs) throws SQLException {
        Sach s = new Sach();
        s.setMaSach(rs.getInt("ma_sach"));
        s.setIsbn(rs.getString("isbn"));
        s.setTenSach(rs.getString("ten_sach"));
        s.setTacGia(rs.getString("tac_gia"));
        s.setMaTheLoai(rs.getInt("ma_the_loai"));
        s.setTenTheLoai(rs.getString("ten_the_loai"));
        s.setNhaXuatBan(rs.getString("nha_xuat_ban"));
        s.setNamXuatBan(rs.getInt("nam_xuat_ban"));
        s.setSoLuongTong(rs.getInt("so_luong_tong"));
        s.setSoLuongCon(rs.getInt("so_luong_con"));
        s.setViTriKe(rs.getString("vi_tri_ke"));
        s.setMoTa(rs.getString("mo_ta"));
        s.setTrangThai(rs.getBoolean("trang_thai"));
        Timestamp ts = rs.getTimestamp("ngay_cap_nhat");
        if (ts != null) {
            s.setNgayCapNhat(ts.toLocalDateTime());
        }
        return s;
    }
}
