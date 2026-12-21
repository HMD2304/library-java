package org.example.quanliphieumuon.dao;

import com.library.controller.MainController;
import vn.library.db.CardNumbers;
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
        String sql = "SELECT card_number, full_name FROM readers WHERE is_active = TRUE "
                + "AND membership_status = 'Đang hoạt động' ORDER BY full_name";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) list.add(result.getString("card_number") + " - " + result.getString("full_name"));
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
      List<MuonTraItem> list=new ArrayList<>();
      StringBuilder sql=new StringBuilder("""
        SELECT t.ticket_id,t.returned_at,r.card_number,r.full_name,r.phone,r.phone_cccd,b.book_id,b.title,l.borrowed_at,l.due_at
        FROM loan_copy_tickets t JOIN loan_items i ON i.loan_item_id=t.loan_item_id
        JOIN loans l ON l.loan_id=i.loan_id JOIN readers r ON r.reader_id=l.reader_id
        JOIN books b ON b.book_id=i.book_id WHERE 1=1
        """);
      if(onlyOverdue)sql.append(" AND t.returned_at IS NULL AND l.due_at < CURDATE()");
      boolean filter=keyword!=null&&!keyword.isBlank();
      if(filter)sql.append(" AND (r.full_name LIKE ? OR r.card_number LIKE ? OR b.title LIKE ? OR CONCAT('PM-',t.ticket_id) LIKE ? OR r.phone LIKE ? OR r.phone_cccd LIKE ? OR CAST(b.book_id AS CHAR) LIKE ?)");
      sql.append(" ORDER BY l.loan_id DESC,i.loan_item_id,t.copy_number");
      try(Connection c=DatabaseConnection.getConnection();PreparedStatement ps=c.prepareStatement(sql.toString())){
        if(filter)for(int n=1;n<=7;n++)ps.setString(n,"%"+keyword.trim()+"%");
        try(ResultSet rs=ps.executeQuery()){while(rs.next()){
          LocalDate start=rs.getDate("borrowed_at").toLocalDate(), due=rs.getDate("due_at").toLocalDate();
          Date rd=rs.getDate("returned_at"); LocalDate returned=rd==null?null:rd.toLocalDate();
          LocalDate end=returned==null?LocalDate.now():returned;
          long late=Math.max(0,ChronoUnit.DAYS.between(due,end));
          String status=returned!=null?"Đã trả":late>0?"Quá hạn":"Đang mượn";
          list.add(new MuonTraItem(rs.getLong("ticket_id"),rs.getString("card_number"),rs.getString("full_name"),
            String.valueOf(rs.getLong("book_id")),rs.getString("title"),rs.getString("phone"),rs.getString("phone_cccd"),start,due,returned,status,late));
        }} loiCuoi="";
      }catch(SQLException e){loiCuoi=e.getMessage();} return list;
    }
    public String lapPhieuMuon(String readerId, String bookId, int quantity, LocalDate borrowedAt, LocalDate dueAt) {
        return lapPhieuMuon(readerId, "", "", null, java.util.Map.of(Long.parseLong(bookId.trim()), quantity), borrowedAt, dueAt);
    }

    public String lapPhieuMuon(String readerId, String fullName, String phone, String cccd,
                               java.util.Map<Long, Integer> books, LocalDate borrowedAt, LocalDate dueAt) {
        Connection connection = null;
        try {
            long readerKey = 0;
            long userId = MainController.signedInUserId();
            if (userId <= 0) return "Phiên đăng nhập không hợp lệ. Hãy đăng nhập lại.";
            if (books == null || books.isEmpty()) return "Hãy thêm ít nhất một đầu sách vào phiếu.";
            if (borrowedAt == null || dueAt == null || dueAt.isBefore(borrowedAt)) return "Ngày trả phải sau hoặc bằng ngày mượn.";

            connection = DatabaseConnection.getConnection();
            connection.setAutoCommit(false);
            if (readerId != null && !readerId.isBlank()) {
                try (PreparedStatement check = connection.prepareStatement(
                        "SELECT reader_id FROM readers WHERE card_number = ? AND is_active = TRUE AND membership_status = 'Đang hoạt động' FOR UPDATE")) {
                    check.setString(1, readerId.trim());
                    try (ResultSet result = check.executeQuery()) {
                        if (!result.next()) throw new SQLException("Độc giả không hoạt động hoặc không tồn tại.");
                        readerKey = result.getLong(1);
                    }
                }
                if (phone != null && !phone.isBlank() && !phone.replaceAll("[\\s-]", "").matches("[0-9]+"))
                    throw new SQLException("Số điện thoại chỉ được nhập chữ số.");
                if (cccd != null && !cccd.isBlank() && !cccd.trim().matches("[0-9]+"))
                    throw new SQLException("CCCD/CMND chỉ được nhập chữ số.");
                if ((fullName != null && !fullName.isBlank()) || (phone != null && !phone.isBlank())
                        || (cccd != null && !cccd.isBlank())) {
                    try (PreparedStatement updateReader = connection.prepareStatement(
                            "UPDATE readers SET full_name = COALESCE(NULLIF(?, ''), full_name), " +
                            "phone = COALESCE(NULLIF(?, ''), phone), " +
                            "phone_cccd = COALESCE(NULLIF(?, ''), phone_cccd) WHERE reader_id = ?")) {
                        updateReader.setString(1, fullName == null ? "" : fullName.trim());
                        updateReader.setString(2, phone == null ? "" : phone.replaceAll("[\\s-]", ""));
                        updateReader.setString(3, cccd == null ? "" : cccd.trim());
                        updateReader.setLong(4, readerKey); updateReader.executeUpdate();
                    }
                }
            } else {
                String cleanName = fullName == null ? "" : fullName.trim();
                String cleanPhone = phone == null ? "" : phone.replaceAll("[\\s-]", "");
                if (cleanName.isBlank() || !cleanPhone.matches("[0-9]+"))
                    throw new SQLException("Nhập họ tên và số điện thoại hợp lệ cho độc giả mới.");
                if (cccd == null || !cccd.trim().matches("[0-9]+"))
                    throw new SQLException("Nhập CCCD/CMND (chỉ gồm chữ số) cho độc giả mới.");
                long generatedId;
                try (PreparedStatement insertReader = connection.prepareStatement(
                        "INSERT INTO readers (card_number, full_name, phone, phone_cccd, membership_status, is_active) VALUES (?, ?, ?, ?, 'Đang hoạt động', TRUE)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    insertReader.setString(1, CardNumbers.temporary());
                    insertReader.setString(2, cleanName); insertReader.setString(3, cleanPhone); insertReader.setString(4, cccd.trim());
                    insertReader.executeUpdate();
                    try (ResultSet keys = insertReader.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Không tạo được hồ sơ độc giả.");
                        generatedId = keys.getLong(1);
                    }
                }
                readerKey = generatedId;
                try (PreparedStatement updateCard = connection.prepareStatement("UPDATE readers SET card_number = ? WHERE reader_id = ?")) {
                    updateCard.setString(1, CardNumbers.next(connection, generatedId));
                    updateCard.setLong(2, generatedId); updateCard.executeUpdate();
                }
            }
            for (var entry : books.entrySet()) {
                if (entry.getValue() == null || entry.getValue() <= 0) throw new SQLException("Số lượng từng đầu sách phải lớn hơn 0.");
                try (PreparedStatement check = connection.prepareStatement(
                        "SELECT available_copies FROM books WHERE book_id = ? AND is_active = TRUE FOR UPDATE")) {
                    check.setLong(1, entry.getKey());
                    try (ResultSet result = check.executeQuery()) {
                        if (!result.next()) throw new SQLException("Không tìm thấy sách hoặc sách đã ngừng sử dụng: " + entry.getKey());
                        if (result.getInt(1) < entry.getValue()) throw new SQLException("Sách mã " + entry.getKey() + " chỉ còn " + result.getInt(1) + " cuốn.");
                    }
                }
            }
            long loanId;
            try (PreparedStatement insert = connection.prepareStatement(
                    "INSERT INTO loans (reader_id, created_by, borrowed_at, due_at, status) VALUES (?, ?, ?, ?, 'OPEN')",
                    Statement.RETURN_GENERATED_KEYS)) {
                insert.setLong(1, readerKey); insert.setLong(2, userId);
                insert.setDate(3, Date.valueOf(borrowedAt)); insert.setDate(4, Date.valueOf(dueAt));
                insert.executeUpdate();
                try (ResultSet keys = insert.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("Không lấy được mã phiếu mượn mới.");
                    loanId = keys.getLong(1);
                }
            }
            for (var entry : books.entrySet()) {
                try (PreparedStatement item = connection.prepareStatement(
                        "INSERT INTO loan_items (loan_id, book_id, quantity, returned_quantity) VALUES (?, ?, ?, 0)", Statement.RETURN_GENERATED_KEYS)) {
                    item.setLong(1, loanId); item.setLong(2, entry.getKey()); item.setInt(3, entry.getValue()); item.executeUpdate();
                    try (ResultSet keys=item.getGeneratedKeys()) {
                      if(!keys.next())throw new SQLException("Không tạo được dòng phiếu.");
                      long itemId=keys.getLong(1);
                      try(PreparedStatement ticket=connection.prepareStatement("INSERT INTO loan_copy_tickets(loan_item_id,copy_number) VALUES (?,?)")){
                        for(int n=1;n<=entry.getValue();n++){ticket.setLong(1,itemId);ticket.setInt(2,n);ticket.addBatch();} ticket.executeBatch();
                      }
                    }
                }
                try (PreparedStatement update = connection.prepareStatement(
                        "UPDATE books SET available_copies = available_copies - ? WHERE book_id = ? AND available_copies >= ?")) {
                    update.setInt(1, entry.getValue()); update.setLong(2, entry.getKey()); update.setInt(3, entry.getValue());
                    if (update.executeUpdate() != 1) throw new SQLException("Không thể cập nhật tồn kho cho mã sách " + entry.getKey());
                }
            }
            connection.commit(); loiCuoi = ""; return "OK";
        } catch (Exception exception) {
            rollback(connection); loiCuoi = exception.getMessage(); return "Lỗi CSDL: " + loiCuoi;
        } finally { resetAndClose(connection); }
    }

    /** Toggle one physical copy, retaining its ticket ID for undo. */
    public String capNhatTrangThaiTraSach(long ticketId,boolean returned){
      try(Connection c=DatabaseConnection.getConnection()){
        c.setAutoCommit(false);
        try{
          long itemId,loanId,bookId; boolean wasReturned;
          try(PreparedStatement ps=c.prepareStatement("""
            SELECT t.loan_item_id,i.loan_id,i.book_id,t.returned_at FROM loan_copy_tickets t
            JOIN loan_items i ON i.loan_item_id=t.loan_item_id JOIN loans l ON l.loan_id=i.loan_id
            WHERE t.ticket_id=? FOR UPDATE
            """)){ps.setLong(1,ticketId);try(ResultSet rs=ps.executeQuery()){
              if(!rs.next())throw new SQLException("Không tìm thấy phiếu.");
              itemId=rs.getLong(1);loanId=rs.getLong(2);bookId=rs.getLong(3);wasReturned=rs.getDate(4)!=null;
            }}
          if(wasReturned!=returned){
            String stock=returned?"UPDATE books SET available_copies=available_copies+1 WHERE book_id=? AND available_copies<total_copies":
              "UPDATE books SET available_copies=available_copies-1 WHERE book_id=? AND available_copies>0";
            try(PreparedStatement ps=c.prepareStatement(stock)){ps.setLong(1,bookId);if(ps.executeUpdate()!=1)throw new SQLException("Số lượng tồn kho không đủ để cập nhật.");}
            try(PreparedStatement ps=c.prepareStatement(returned?"UPDATE loan_copy_tickets SET returned_at=CURDATE() WHERE ticket_id=?":"UPDATE loan_copy_tickets SET returned_at=NULL WHERE ticket_id=?")){ps.setLong(1,ticketId);ps.executeUpdate();}
            try(PreparedStatement ps=c.prepareStatement("""
              UPDATE loan_items SET returned_quantity=returned_quantity+?,
              returned_at=CASE WHEN returned_quantity=quantity THEN CURDATE() ELSE NULL END WHERE loan_item_id=?
              """)){ps.setInt(1,returned?1:-1);ps.setLong(2,itemId);ps.executeUpdate();}
            try(PreparedStatement ps=c.prepareStatement("""
              UPDATE loans SET status=CASE WHEN NOT EXISTS (SELECT 1 FROM loan_items WHERE loan_id=? AND returned_quantity<quantity)
              THEN 'RETURNED' ELSE 'OPEN' END WHERE loan_id=?
              """)){ps.setLong(1,loanId);ps.setLong(2,loanId);ps.executeUpdate();}
          }
          c.commit();loiCuoi="";return "OK";
        }catch(SQLException e){c.rollback();throw e;}finally{c.setAutoCommit(true);}
      }catch(SQLException e){loiCuoi=e.getMessage();return "Không thể cập nhật trả sách: "+loiCuoi;}
    }
    /**
     * Remove reader history and reader profile only if every borrowed copy was returned.
     */
    public String xoaDocGiaNeuDaTraHet(String cardNumber) {
        Connection connection = null;
        try {
            connection = DatabaseConnection.getConnection();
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
            loiCuoi = "";
            return "OK";
        } catch (Exception exception) {
            rollback(connection);
            loiCuoi = exception.getMessage();
            return "Không thể xóa hồ sơ: " + loiCuoi;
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
