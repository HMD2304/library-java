package vn.library.db;
import java.sql.*;
import java.util.ArrayList;
public final class LoanTickets {
  private LoanTickets() {}
  public static void ensureSchema(Database db) throws SQLException {
    try (Connection c=db.getConnection(); Statement st=c.createStatement()) {
      st.executeUpdate("CREATE TABLE IF NOT EXISTS loan_copy_tickets (     ticket_id BIGINT PRIMARY KEY AUTO_INCREMENT,     loan_item_id BIGINT NOT NULL,     copy_number INT NOT NULL,     returned_at DATE NULL,     CONSTRAINT fk_copy_ticket_item FOREIGN KEY (loan_item_id) REFERENCES loan_items(loan_item_id) ON UPDATE CASCADE ON DELETE CASCADE,     UNIQUE KEY uq_copy_ticket (loan_item_id, copy_number) ) ENGINE=InnoDB");
      c.setAutoCommit(false);
      try {
        record Item(long id,int quantity,int returned,Date date) {}
        var items=new ArrayList<Item>();
        try (ResultSet rs=st.executeQuery("SELECT i.loan_item_id,i.quantity,i.returned_quantity,i.returned_at FROM loan_items i WHERE (SELECT COUNT(*) FROM loan_copy_tickets t WHERE t.loan_item_id=i.loan_item_id) < i.quantity")) {
          while(rs.next()) items.add(new Item(rs.getLong(1),rs.getInt(2),rs.getInt(3),rs.getDate(4)));
        }
        try (PreparedStatement insert=c.prepareStatement("INSERT IGNORE INTO loan_copy_tickets(loan_item_id,copy_number,returned_at) VALUES (?,?,?)")) {
          for (Item i:items) for(int n=1;n<=i.quantity();n++) {
            insert.setLong(1,i.id()); insert.setInt(2,n);
            if(n<=i.returned()) insert.setDate(3,i.date()==null?Date.valueOf(java.time.LocalDate.now()):i.date());
            else insert.setNull(3,Types.DATE);
            insert.addBatch();
          }
          insert.executeBatch();
        }
        c.commit();
      } catch(SQLException e) { c.rollback(); throw e; } finally {c.setAutoCommit(true);}
    }
  }
}
