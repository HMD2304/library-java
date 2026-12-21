package com.library.controller;
import com.library.model.RecentActivity;
import com.library.util.DatabaseTaskRunner;
import com.library.util.TablePresentation;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import vn.library.db.Database;
import vn.library.service.LibraryResetService;
import java.sql.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
public class DashboardController {
  @FXML private Label lblTotalBooks,lblTotalReaders,lblBorrowing,lblOverdue;
  @FXML private ComboBox<String> cmbStatusFilter;
  @FXML private TableView<RecentActivity> tblRecentActivities;
  @FXML private TableColumn<RecentActivity,String> colTicketId,colReaderId,colReaderName,colBookId,colBookTitle,colBorrowDate,colDueDate,colStatus;
  @FXML private TitledPane resetPane;
  private final ObservableList<RecentActivity> activities=FXCollections.observableArrayList();
  private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("dd/MM/yyyy");
  private static final String ALL="Tất cả trạng thái";
  @FXML public void initialize(){
    resetPane.setVisible(MainController.isAdmin());resetPane.setManaged(MainController.isAdmin());
    cmbStatusFilter.setItems(FXCollections.observableArrayList(ALL,"Đang mượn","Đã trả","Quá hạn"));cmbStatusFilter.setValue(ALL);
    colTicketId.setCellValueFactory(v->new javafx.beans.property.SimpleStringProperty(v.getValue().getTicketId()));
    colReaderId.setCellValueFactory(v->new javafx.beans.property.SimpleStringProperty(v.getValue().getReaderId()));
    colReaderName.setCellValueFactory(v->new javafx.beans.property.SimpleStringProperty(v.getValue().getReaderName()));
    colBookId.setCellValueFactory(v->new javafx.beans.property.SimpleStringProperty(v.getValue().getBookId()));
    colBookTitle.setCellValueFactory(v->new javafx.beans.property.SimpleStringProperty(v.getValue().getBookTitle()));
    colBorrowDate.setCellValueFactory(v->new javafx.beans.property.SimpleStringProperty(v.getValue().getBorrowDate()));
    colDueDate.setCellValueFactory(v->new javafx.beans.property.SimpleStringProperty(v.getValue().getDueDate()));
    colStatus.setCellValueFactory(v->new javafx.beans.property.SimpleStringProperty(v.getValue().getStatus()));
    TablePresentation.wrap(colTicketId,colReaderId,colReaderName,colBookId,colBookTitle,colBorrowDate,colDueDate,colStatus);
    TablePresentation.fitRows(tblRecentActivities,colTicketId,colReaderId,colReaderName,colBookId,colBookTitle,colBorrowDate,colDueDate,colStatus);
    tblRecentActivities.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
    FilteredList<RecentActivity> filtered=new FilteredList<>(activities,r->true);
    cmbStatusFilter.valueProperty().addListener((o,old,v)->filtered.setPredicate(r->v==null||ALL.equals(v)||v.equals(r.getStatus())));
    tblRecentActivities.setItems(filtered);loadKpiMetrics();
  }
  @FXML public void loadKpiMetrics(){
    DatabaseTaskRunner.submit(this::snapshot,s->{lblTotalBooks.setText(""+s.books());lblTotalReaders.setText(""+s.readers());
      lblBorrowing.setText(""+s.borrowing());lblOverdue.setText(""+s.overdue());activities.setAll(s.rows());},this::error);
  }
  private record Snapshot(long books,long readers,long borrowing,long overdue,List<RecentActivity> rows){}
  private long count(Connection c,String sql)throws SQLException{try(Statement st=c.createStatement();ResultSet rs=st.executeQuery(sql)){rs.next();return rs.getLong(1);}}
  private Snapshot snapshot()throws SQLException{try(Connection c=Database.configuredConnection()){
    long books=count(c,"SELECT COUNT(*) FROM books WHERE is_active=TRUE"),readers=count(c,"SELECT COUNT(*) FROM readers WHERE is_active=TRUE");
    long borrowing=count(c,"SELECT COUNT(*) FROM loans WHERE status<>'RETURNED'"),overdue=count(c,"SELECT COUNT(*) FROM loans WHERE status<>'RETURNED' AND due_at<CURDATE()");
    List<RecentActivity> rows=new ArrayList<>();
    try(Statement st=c.createStatement();ResultSet rs=st.executeQuery("""
      SELECT t.ticket_id,t.returned_at,r.card_number,r.full_name,b.book_id,b.title,l.borrowed_at,l.due_at
      FROM loan_copy_tickets t JOIN loan_items i ON i.loan_item_id=t.loan_item_id JOIN loans l ON l.loan_id=i.loan_id
      JOIN readers r ON r.reader_id=l.reader_id JOIN books b ON b.book_id=i.book_id
      ORDER BY l.loan_id DESC,t.ticket_id DESC LIMIT 50
      """)){while(rs.next()){
      String status=rs.getDate("returned_at")!=null?"Đã trả":rs.getDate("due_at").toLocalDate().isBefore(java.time.LocalDate.now())?"Quá hạn":"Đang mượn";
      rows.add(new RecentActivity(rs.getDate("returned_at")==null?"PM-"+rs.getLong("ticket_id"):"",rs.getString("card_number"),rs.getString("full_name"),
        rs.getString("book_id"),rs.getString("title"),rs.getDate("borrowed_at").toLocalDate().format(DATE),rs.getDate("due_at").toLocalDate().format(DATE),status));
    }} return new Snapshot(books,readers,borrowing,overdue,rows);
  }}
  @FXML private void resetData(){
    if(!MainController.isAdmin())return;
    Dialog<ButtonType> dialog=new Dialog<>();dialog.setTitle("Đặt lại dữ liệu thư viện");
    dialog.setHeaderText("Xóa sách, độc giả, phiếu mượn, thể loại và các tài khoản khác.");
    ButtonType confirm=new ButtonType("Xóa dữ liệu",ButtonBar.ButtonData.OK_DONE);
    dialog.getDialogPane().getButtonTypes().addAll(confirm,ButtonType.CANCEL);
    PasswordField password=new PasswordField();password.setPromptText("Mật khẩu quản trị viên hiện tại");
    Label hint=new Label("Thao tác không thể hoàn tác. Tài khoản quản trị hiện tại được giữ lại.");hint.setWrapText(true);
    dialog.getDialogPane().setContent(new VBox(10,hint,password));
    dialog.getDialogPane().lookupButton(confirm).disableProperty().bind(password.textProperty().isEmpty());
    if(dialog.showAndWait().orElse(ButtonType.CANCEL)!=confirm)return;
    String supplied=password.getText();password.clear();resetPane.setDisable(true);
    DatabaseTaskRunner.submit(()->LibraryResetService.reset(MainController.signedInUserId(),supplied),result->{
      resetPane.setDisable(false);resetPane.setExpanded(false);loadKpiMetrics();
      Alert a=new Alert(Alert.AlertType.INFORMATION);a.setHeaderText("Đã đặt lại dữ liệu");a.setContentText(result);a.show();
    },e->{resetPane.setDisable(false);error(e);});
  }
  private void error(Exception e){Alert a=new Alert(Alert.AlertType.ERROR);a.setHeaderText("Không thể hoàn tất thao tác");a.setContentText(e.getMessage());a.show();}
}
