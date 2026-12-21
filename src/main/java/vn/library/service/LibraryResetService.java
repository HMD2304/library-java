package vn.library.service;
import com.library.controller.MainController;
import org.mindrot.jbcrypt.BCrypt;
import vn.library.db.Database;
import java.sql.*;
import java.nio.file.*;
import java.util.ArrayList;
public final class LibraryResetService {
  private LibraryResetService(){}
  public static String reset(long userId,String password)throws SQLException{
    if(userId<=0||!MainController.isAdmin()||password==null||password.isEmpty())throw new SQLException("Chỉ quản trị viên được đặt lại dữ liệu.");
    var covers=new ArrayList<String>();
    try(Connection c=Database.configuredConnection()){c.setAutoCommit(false);
      try{
        try(PreparedStatement ps=c.prepareStatement("SELECT password_hash FROM users WHERE user_id=? AND role='ADMIN' AND is_active=TRUE FOR UPDATE")){
          ps.setLong(1,userId);try(ResultSet rs=ps.executeQuery()){if(!rs.next()||!BCrypt.checkpw(password,rs.getString(1)))throw new SQLException("Mật khẩu quản trị viên không đúng.");}
        }
        try(Statement st=c.createStatement();ResultSet rs=st.executeQuery("SELECT cover_path FROM books WHERE cover_path IS NOT NULL")){while(rs.next())covers.add(rs.getString(1));}
        try(Statement st=c.createStatement()){for(String table:new String[]{"loan_copy_tickets","loan_items","loans","readers","books","categories"})st.executeUpdate("DELETE FROM "+table);}
        try(PreparedStatement ps=c.prepareStatement("DELETE FROM users WHERE user_id<>?")){ps.setLong(1,userId);ps.executeUpdate();}
        c.commit();
      }catch(SQLException|RuntimeException e){c.rollback();throw e;}finally{c.setAutoCommit(true);}
    }
    int failed=0;
    Path base=Path.of("data","book-covers").toAbsolutePath().normalize();
    for(String stored:covers){try{
      if(stored==null||stored.isBlank())continue;
      Path p=Path.of(stored).toAbsolutePath().normalize();
      if(p.getParent()!=null&&p.getParent().equals(base)&&!Files.isSymbolicLink(p))Files.deleteIfExists(p);
    }catch(Exception e){failed++;}}
    return failed==0?"Dữ liệu thư viện đã được xóa. Tài khoản quản trị hiện tại vẫn được giữ.":
      "Dữ liệu đã được xóa, nhưng một số ảnh bìa chưa thể xóa khỏi thư mục.";
  }
}
