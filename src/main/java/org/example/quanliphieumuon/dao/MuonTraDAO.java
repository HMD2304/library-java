package org.example.quanliphieumuon.dao;

import com.library.controller.MainController;
import org.example.quanliphieumuon.model.MuonTraItem;
import org.example.quanliphieumuon.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/** Borrow/return data access adapted to the shared English-named schema. */
public class MuonTraDAO {
    private String loiCuoi = "";

    public List<String> getDanhSachDocGiaHoatDong() {
        List<String> list = new ArrayList<>();
        String sql = "SELECT reader_id, full_name FROM readers WHERE is_active = TRUE "
                + "AND membership_status = 'Đang hoạt động' ORDER BY full_name";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) list.add(result.getLong("reader_id") + " - " + result.getString("full_name"));
            loiCuoi = "";
        } catch (SQLException exception) {
            loiCuoi = exception.getMessage();
        }
        return list;
    }

    public List<String> getDanhSachSach() {
        List<String> list = new ArrayList<>();
        String sql = "SELECT book_id, title, available_copies FROM books "
                + "WHERE is_active = TRUE AND available_copies > 0 ORDER BY title";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                list.add(result.getLong("book_id") + " - " + result.getString("title")
                        + " (Còn: " + result.getInt("available_copies") + ")");
            }
            loiCuoi = "";
        } catch (SQLException exception) {
            loiCuoi = exception.getMessage();
        }
        return list;
    }

    public List<MuonTraItem> getDanhSachMuonTra(boolean onlyOverdue, String keyword) {
        List<MuonTraItem> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("""
            SELECT l.loan_id, r.card_number, r.full_name, b.book_id, b.title,
                   i.quantity, i.returned_quantity, l.borrowed_at, l.due_at,
                   i.returned_at, l.status
            FROM loans l
            JOIN readers r ON r.reader_id = l.reader_id
            JOIN loan_items i ON i.loan_id = l.loan_id
            JOIN books b ON b.book_id = i.book_id
            WHERE 1=1
            """);
        if (onlyOverdue) sql.append(" AND l.status <> 'RETURNED' AND l.due_at < CURDATE() AND i.returned_quantity < i.quantity");
        boolean filter = keyword != null && !keyword.isBlank();
        if (filter) sql.append(" AND (r.full_name LIKE ? OR r.card_number LIKE ? OR b.title LIKE ? OR CAST(l.loan_id AS CHAR) LIKE ?)");
        sql.append(" ORDER BY l.loan_id DESC");

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            if (filter) {
                String pattern = "%" + keyword.trim() + "%";
                for (int i = 1; i <= 4; i++) statement.setString(i, pattern);
            }
            try (ResultSet result = statement.executeQuery()) {
                LocalDate today = LocalDate.now();
                while (result.next()) {
                    LocalDate borrowedAt = result.getDate("borrowed_at").toLocalDate();
                    LocalDate dueAt = result.getDate("due_at").toLocalDate();
                    Date returnedDate = result.getDate("returned_at");
                    LocalDate returnedAt = returnedDate == null ? null : returnedDate.toLocalDate();
                    int quantity = result.getInt("quantity");
                    int outstanding = quantity - result.getInt("returned_quantity");
                    String dbStatus = result.getString("status");
                    String displayStatus = "RETURNED".equals(dbStatus) || outstanding == 0
                            ? "Đã trả" : (today.isAfter(dueAt) ? "Quá hạn" : "Đang mượn");
                    long overdueDays = 0;
                    if (outstanding > 0 && today.isAfter(dueAt)) overdueDays = ChronoUnit.DAYS.between(dueAt, today);
                    else if (returnedAt != null && returnedAt.isAfter(dueAt)) overdueDays = ChronoUnit.DAYS.between(dueAt, returnedAt);

                    list.add(new MuonTraItem(
                            result.getInt("loan_id"), result.getString("card_number"), result.getString("full_name"),
                            String.valueOf(result.getLong("book_id")), result.getString("title"), quantity,
                            borrowedAt, dueAt, returnedAt, displayStatus, overdueDays
                    ));
                }
            }
            loiCuoi = "";
        } catch (SQLException exception) {
            loiCuoi = exception.getMessage();
        }
        return list;
    }

    public String lapPhieuMuon(String readerId, String bookId, int quantity, LocalDate borrowedAt, LocalDate dueAt) {
        Connection connection = null;
        try {
            long readerKey = Long.parseLong(readerId.trim());
            long bookKey = Long.parseLong(bookId.trim());
            long userId = MainController.signedInUserId();
            if (userId <= 0) return "Phiên đăng nhập không hợp lệ. Hãy đăng nhập lại.";
            if (quantity <= 0) return "Số lượng mượn phải lớn hơn 0.";

            connection = DatabaseConnection.getConnection();
            connection.setAutoCommit(false);
            int available;
            try (PreparedStatement check = connection.prepareStatement(
                    "SELECT available_copies FROM books WHERE book_id = ? AND is_active = TRUE FOR UPDATE")) {
                check.setLong(1, bookKey);
                try (ResultSet result = check.executeQuery()) {
                    if (!result.next()) throw new SQLException("Không tìm thấy sách hoặc sách đã ngừng sử dụng.");
                    available = result.getInt(1);
                }
            }
            try (PreparedStatement check = connection.prepareStatement(
                    "SELECT 1 FROM readers WHERE reader_id = ? AND is_active = TRUE AND membership_status = 'Đang hoạt động'")) {
                check.setLong(1, readerKey);
                try (ResultSet result = check.executeQuery()) {
                    if (!result.next()) throw new SQLException("Thẻ độc giả không hoạt động hoặc không tồn tại.");
                }
            }
            if (available < quantity) throw new SQLException("Kho chỉ còn " + available + " cuốn sách này.");

            long loanId;
            try (PreparedStatement insert = connection.prepareStatement(
                    "INSERT INTO loans (reader_id, created_by, borrowed_at, due_at, status) VALUES (?, ?, ?, ?, 'OPEN')",
                    Statement.RETURN_GENERATED_KEYS)) {
                insert.setLong(1, readerKey);
                insert.setLong(2, userId);
                insert.setDate(3, Date.valueOf(borrowedAt));
                insert.setDate(4, Date.valueOf(dueAt));
                insert.executeUpdate();
                try (ResultSet keys = insert.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("Không lấy được mã phiếu mượn mới.");
                    loanId = keys.getLong(1);
                }
            }
            try (PreparedStatement insertItem = connection.prepareStatement(
                    "INSERT INTO loan_items (loan_id, book_id, quantity, returned_quantity) VALUES (?, ?, ?, 0)")) {
                insertItem.setLong(1, loanId);
                insertItem.setLong(2, bookKey);
                insertItem.setInt(3, quantity);
                insertItem.executeUpdate();
            }
            try (PreparedStatement updateBook = connection.prepareStatement(
                    "UPDATE books SET available_copies = available_copies - ? WHERE book_id = ? AND available_copies >= ?")) {
                updateBook.setInt(1, quantity);
                updateBook.setLong(2, bookKey);
                updateBook.setInt(3, quantity);
                if (updateBook.executeUpdate() != 1) throw new SQLException("Không thể cập nhật số lượng sách trong kho.");
            }
            connection.commit();
            loiCuoi = "";
            return "OK";
        } catch (Exception exception) {
            rollback(connection);
            loiCuoi = exception.getMessage();
            return "Lỗi CSDL: " + loiCuoi;
        } finally {
            resetAndClose(connection);
        }
    }

    public String traSach(int loanId, String bookId, int ignoredQuantity) {
        Connection connection = null;
        try {
            long bookKey = Long.parseLong(bookId.trim());
            connection = DatabaseConnection.getConnection();
            connection.setAutoCommit(false);
            int outstanding;
            try (PreparedStatement query = connection.prepareStatement(
                    "SELECT quantity, returned_quantity FROM loan_items WHERE loan_id = ? AND book_id = ? FOR UPDATE")) {
                query.setInt(1, loanId);
                query.setLong(2, bookKey);
                try (ResultSet result = query.executeQuery()) {
                    if (!result.next()) throw new SQLException("Không tìm thấy chi tiết phiếu mượn.");
                    outstanding = result.getInt("quantity") - result.getInt("returned_quantity");
                }
            }
            if (outstanding <= 0) throw new SQLException("Sách trong phiếu này đã được trả.");
            try (PreparedStatement update = connection.prepareStatement(
                    "UPDATE loan_items SET returned_quantity = quantity, returned_at = CURDATE() WHERE loan_id = ? AND book_id = ?")) {
                update.setInt(1, loanId);
                update.setLong(2, bookKey);
                update.executeUpdate();
            }
            try (PreparedStatement update = connection.prepareStatement(
                    "UPDATE books SET available_copies = LEAST(total_copies, available_copies + ?) WHERE book_id = ?")) {
                update.setInt(1, outstanding);
                update.setLong(2, bookKey);
                update.executeUpdate();
            }
            try (PreparedStatement updateLoan = connection.prepareStatement("""
                    UPDATE loans SET status = CASE
                      WHEN NOT EXISTS (SELECT 1 FROM loan_items WHERE loan_id = ? AND returned_quantity < quantity)
                      THEN 'RETURNED' ELSE 'OPEN' END
                    WHERE loan_id = ?
                    """)) {
                updateLoan.setInt(1, loanId);
                updateLoan.setInt(2, loanId);
                updateLoan.executeUpdate();
            }
            connection.commit();
            loiCuoi = "";
            return "OK";
        } catch (Exception exception) {
            rollback(connection);
            loiCuoi = exception.getMessage();
            return "Lỗi khi trả sách: " + loiCuoi;
        } finally {
            resetAndClose(connection);
        }
    }

    public String getLoiCuoi() { return loiCuoi; }

    private void rollback(Connection connection) {
        if (connection == null) return;
        try { connection.rollback(); }
        catch (SQLException ignored) { }
    }

    private void resetAndClose(Connection connection) {
        if (connection == null) return;
        try { connection.setAutoCommit(true); }
        catch (SQLException ignored) { }
        try { connection.close(); }
        catch (SQLException ignored) { }
    }
}
