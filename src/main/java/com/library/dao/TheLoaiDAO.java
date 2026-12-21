package com.library.dao;

import com.library.model.TheLoai;
import com.library.util.DBConnection; // Lớp kết nối JDBC do Thành viên 1 cung cấp

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class TheLoaiDAO {

    public List<TheLoai> getAll(String keyword, Boolean onlyActive) throws SQLException {
        List<TheLoai> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("""
            SELECT tl.ma_the_loai, tl.ten_the_loai, tl.mo_ta, tl.trang_thai, tl.ngay_tao,
                   COUNT(s.ma_sach) AS so_luong_sach
            FROM the_loai tl
            LEFT JOIN sach s ON tl.ma_the_loai = s.ma_the_loai
            WHERE 1=1
            """);

        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (tl.ten_the_loai LIKE ? OR tl.mo_ta LIKE ?)");
        }
        if (onlyActive != null) {
            sql.append(" AND tl.trang_thai = ?");
        }
        sql.append(" GROUP BY tl.ma_the_loai ORDER BY tl.ma_the_loai ASC");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            int idx = 1;
            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim() + "%";
                ps.setString(idx++, pattern);
                ps.setString(idx++, pattern);
            }
            if (onlyActive != null) {
                ps.setBoolean(idx, onlyActive);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    TheLoai tl = new TheLoai();
                    tl.setMaTheLoai(rs.getInt("ma_the_loai"));
                    tl.setTenTheLoai(rs.getString("ten_the_loai"));
                    tl.setMoTa(rs.getString("mo_ta"));
                    tl.setTrangThai(rs.getBoolean("trang_thai"));
                    Timestamp ts = rs.getTimestamp("ngay_tao");
                    if (ts != null) {
                        tl.setNgayTao(ts.toLocalDateTime());
                    }
                    tl.setSoLuongSach(rs.getInt("so_luong_sach"));
                    list.add(tl);
                }
            }
            var ids=new java.util.HashMap<Integer,java.util.StringJoiner>();
            try(Statement st=conn.createStatement();ResultSet rs=st.executeQuery("SELECT category_id,book_id FROM books WHERE category_id IS NOT NULL ORDER BY book_id")){
                while(rs.next())ids.computeIfAbsent(rs.getInt(1),k->new java.util.StringJoiner(", ")).add(rs.getString(2));
            }
            for(TheLoai category:list){var codes=ids.get(category.getMaTheLoai());category.setMaSach(codes==null?"":codes.toString());}
        }
        return list;
    }


    /** Find an active category by name, or create it when the librarian types a new name. */
    public TheLoai findOrCreateByName(String name) throws SQLException {
        String normalized = name == null ? "" : name.trim();
        if (normalized.isEmpty()) {
            throw new SQLException("Vui lòng chọn hoặc nhập tên thể loại.");
        }
        String sql = "SELECT ma_the_loai, ten_the_loai, mo_ta, trang_thai FROM the_loai WHERE LOWER(ten_the_loai) = LOWER(?) LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, normalized);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    TheLoai found = new TheLoai();
                    found.setMaTheLoai(rs.getInt("ma_the_loai"));
                    found.setTenTheLoai(rs.getString("ten_the_loai"));
                    found.setMoTa(rs.getString("mo_ta"));
                    found.setTrangThai(rs.getBoolean("trang_thai"));
                    if (!found.isTrangThai()) {
                        throw new SQLException("Thể loại này đang ngừng sử dụng. Hãy chọn thể loại khác.");
                    }
                    return found;
                }
            }
        }
        TheLoai created = new TheLoai(0, normalized, "", true);
        if (!insert(created)) throw new SQLException("Không thể tạo thể loại mới.");
        return created;
    }

    public boolean insert(TheLoai tl) throws SQLException {
        String sql = "INSERT INTO the_loai (ten_the_loai, mo_ta, trang_thai) VALUES (?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, tl.getTenTheLoai().trim());
            ps.setString(2, tl.getMoTa() == null ? "" : tl.getMoTa().trim());
            ps.setBoolean(3, tl.isTrangThai());
            int rows = ps.executeUpdate();
            if (rows > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        tl.setMaTheLoai(keys.getInt(1));
                    }
                }
                return true;
            }
        }
        return false;
    }

    public boolean update(TheLoai tl) throws SQLException {
        String sql = "UPDATE the_loai SET ten_the_loai = ?, mo_ta = ?, trang_thai = ? WHERE ma_the_loai = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tl.getTenTheLoai().trim());
            ps.setString(2, tl.getMoTa() == null ? "" : tl.getMoTa().trim());
            ps.setBoolean(3, tl.isTrangThai());
            ps.setInt(4, tl.getMaTheLoai());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean setTrangThai(int maTheLoai, boolean trangThai) throws SQLException {
        String sql = "UPDATE the_loai SET trang_thai = ? WHERE ma_the_loai = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, trangThai);
            ps.setInt(2, maTheLoai);
            return ps.executeUpdate() > 0;
        }
    }

    public int countBooks(int maTheLoai) throws SQLException {
        String sql = "SELECT COUNT(*) FROM sach WHERE ma_the_loai = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, maTheLoai);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public boolean deletePermanent(int maTheLoai) throws SQLException {
        if (countBooks(maTheLoai) > 0) {
            throw new SQLException("Không thể xóa thể loại đang có sách liên kết. Hãy chọn Ngừng sử dụng.");
        }
        String sql = "DELETE FROM the_loai WHERE ma_the_loai = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, maTheLoai);
            return ps.executeUpdate() > 0;
        }
    }
}
