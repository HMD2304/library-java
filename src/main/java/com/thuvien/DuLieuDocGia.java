package com.thuvien;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

/** Reader data access adapted to the shared library_management schema. */
public class DuLieuDocGia {
    @FunctionalInterface
    private interface Binder { void bind(PreparedStatement statement) throws SQLException; }

    private static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final List<DateTimeFormatter> ACCEPTED_DATES = List.of(
            DateTimeFormatter.ofPattern("dd/MM/yyyy"), DateTimeFormatter.ofPattern("d/M/yyyy"),
            DateTimeFormatter.ofPattern("dd-MM-yyyy"), DateTimeFormatter.ofPattern("d-M-yyyy"),
            DateTimeFormatter.ISO_LOCAL_DATE
    );
    private String loiCuoi = "";

    public String getLoiCuoi() { return loiCuoi; }

    public String chuanHoaNgaySinh(String value) {
        if (value == null || value.isBlank()) return "";
        String original = value.trim();
        LocalDate date = parseDate(original);
        if (date == null) date = parseDate(original.replaceAll("[\\s-]+", "/"));
        return date == null ? original : date.format(DISPLAY_DATE);
    }

    public ObservableList<DocGia> layDanhSach(String keyword) {
        loiCuoi = "";
        ObservableList<DocGia> readers = FXCollections.observableArrayList();
        boolean filter = keyword != null && !keyword.isBlank();
        String sql = """
                SELECT r.card_number, r.full_name, r.phone, r.phone_cccd, r.membership_status,
                       COALESCE((
                           SELECT SUM(li.quantity - li.returned_quantity)
                           FROM loans l JOIN loan_items li ON li.loan_id = l.loan_id
                           WHERE l.reader_id = r.reader_id
                       ), 0) AS borrowed_count
                FROM readers r
                """ + (filter ? " WHERE r.card_number LIKE ? OR r.full_name LIKE ? OR r.phone LIKE ? OR r.phone_cccd LIKE ? OR r.membership_status LIKE ?" : "")
                + " ORDER BY r.card_number";
        try (Connection connection = KetNoiCSDL.layKetNoi();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (filter) {
                String pattern = "%" + keyword.trim() + "%";
                for (int i = 1; i <= 5; i++) statement.setString(i, pattern);
            }
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    DocGia reader=new DocGia(
                            result.getString("card_number"), result.getString("full_name"),
                            result.getString("phone"), result.getString("phone_cccd"),
                            result.getString("membership_status"), result.getInt("borrowed_count")
                    );
                    readers.add(reader);
                }
            }
            var tickets=new java.util.HashMap<String,java.util.StringJoiner>();
            try(var ps=connection.prepareStatement("""
                SELECT r.card_number,t.ticket_id FROM loan_copy_tickets t
                JOIN loan_items i ON i.loan_item_id=t.loan_item_id JOIN loans l ON l.loan_id=i.loan_id
                JOIN readers r ON r.reader_id=l.reader_id WHERE t.returned_at IS NULL ORDER BY t.ticket_id
                """);var rs=ps.executeQuery()){while(rs.next())
                tickets.computeIfAbsent(rs.getString(1),k->new java.util.StringJoiner(", ")).add("PM-"+rs.getLong(2));
            }
            for(DocGia reader:readers){var codes=tickets.get(reader.getMaDocGia());reader.setMaPhieuDangMuon(codes==null?"":codes.toString());}
        } catch (SQLException exception) {
            loiCuoi = message(exception);
        }
        return readers;
    }

    /**
     * Xóa toàn bộ lịch sử mượn và hồ sơ độc giả chỉ khi tất cả đầu sách đã được trả.
     * Transaction bảo đảm không xóa dở dữ liệu nếu có lỗi.
     */
    public boolean xoaDocGiaNeuDaTraHet(String cardNumber) {
        loiCuoi = "";
        try (Connection connection = KetNoiCSDL.layKetNoi()) {
            connection.setAutoCommit(false);
            long readerId;
            try (PreparedStatement find = connection.prepareStatement(
                    "SELECT reader_id FROM readers WHERE card_number = ? FOR UPDATE")) {
                find.setString(1, cardNumber);
                try (ResultSet rs = find.executeQuery()) {
                    if (!rs.next()) throw new SQLException("Không tìm thấy độc giả.");
                    readerId = rs.getLong(1);
                }
            }
            try (PreparedStatement outstanding = connection.prepareStatement("""
                    SELECT COUNT(*) FROM loans l
                    JOIN loan_items li ON li.loan_id = l.loan_id
                    WHERE l.reader_id = ? AND li.returned_quantity < li.quantity
                    """)) {
                outstanding.setLong(1, readerId);
                try (ResultSet rs = outstanding.executeQuery()) {
                    rs.next();
                    if (rs.getInt(1) > 0)
                        throw new SQLException("Độc giả vẫn còn sách chưa trả. Không thể xóa hồ sơ.");
                }
            }
            try (PreparedStatement deleteLoans = connection.prepareStatement(
                    "DELETE FROM loans WHERE reader_id = ?")) {
                deleteLoans.setLong(1, readerId);
                deleteLoans.executeUpdate();
            }
            try (PreparedStatement deleteReader = connection.prepareStatement(
                    "DELETE FROM readers WHERE reader_id = ?")) {
                deleteReader.setLong(1, readerId);
                if (deleteReader.executeUpdate() != 1) throw new SQLException("Không xóa được hồ sơ độc giả.");
            }
            connection.commit();
            return true;
        } catch (SQLException exception) {
            loiCuoi = message(exception);
            return false;
        }
    }

    public boolean capNhatTrangThai(String cardNumber, String status) {
        String normalized = normalizedStatus(status);
        return execute("UPDATE readers SET membership_status = ?, is_active = ? WHERE card_number = ?", statement -> {
            statement.setString(1, normalized);
            statement.setBoolean(2, "Đang hoạt động".equals(normalized));
            statement.setString(3, cardNumber);
        });
    }

    private boolean execute(String sql, Binder binder) {
        loiCuoi = "";
        try (Connection connection = KetNoiCSDL.layKetNoi();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            binder.bind(statement);
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            loiCuoi = message(exception);
            return false;
        }
    }

    private void setBirthDate(PreparedStatement statement, int index, String value) throws SQLException {
        if (value == null || value.isBlank()) {
            statement.setNull(index, Types.DATE);
            return;
        }
        LocalDate date = parseDate(chuanHoaNgaySinh(value));
        if (date == null) throw new SQLException("Ngày sinh không hợp lệ. Dùng định dạng ngày/tháng/năm.");
        statement.setDate(index, Date.valueOf(date));
    }

    private LocalDate parseDate(String value) {
        for (DateTimeFormatter formatter : ACCEPTED_DATES) {
            try { return LocalDate.parse(value, formatter); }
            catch (DateTimeParseException ignored) { }
        }
        return null;
    }

    private String normalizedStatus(String status) {
        if (status == null || status.isBlank()) return "Đang hoạt động";
        return status.trim();
    }

    private String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String message(Throwable exception) {
        return exception.getMessage() == null ? exception.toString() : exception.getMessage();
    }
}
