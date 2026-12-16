package com.library.controller;

import com.library.model.RecentActivity;
import com.library.util.DatabaseTaskRunner;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import vn.library.db.Database;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class DashboardController {
    @FXML private Label lblTotalBooks;
    @FXML private Label lblTotalReaders;
    @FXML private Label lblBorrowing;
    @FXML private Label lblOverdue;
    @FXML private BarChart<String, Number> barChartBorrowReturn;
    @FXML private PieChart pieChartCategories;
    @FXML private ComboBox<String> cmbStatusFilter;
    @FXML private TableView<RecentActivity> tblRecentActivities;
    @FXML private TableColumn<RecentActivity, String> colTicketId;
    @FXML private TableColumn<RecentActivity, String> colReaderName;
    @FXML private TableColumn<RecentActivity, String> colBookTitle;
    @FXML private TableColumn<RecentActivity, String> colBorrowDate;
    @FXML private TableColumn<RecentActivity, String> colDueDate;
    @FXML private TableColumn<RecentActivity, String> colStatus;

    private final ObservableList<RecentActivity> masterActivities = FXCollections.observableArrayList();
    private static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter MONTH_LABEL = DateTimeFormatter.ofPattern("MM/yy");

    @FXML
    public void initialize() {
        setupStatusFilter();
        setupRecentTable();
        loadKpiMetrics();
    }

    @FXML
    public void loadKpiMetrics() {
        DatabaseTaskRunner.submit(this::fetchDashboardSnapshot, snapshot -> {
            lblTotalBooks.setText(String.valueOf(snapshot.totalBooks()));
            lblTotalReaders.setText(String.valueOf(snapshot.totalReaders()));
            lblBorrowing.setText(String.valueOf(snapshot.borrowing()));
            lblOverdue.setText(String.valueOf(snapshot.overdue()));

            barChartBorrowReturn.getData().clear();
            XYChart.Series<String, Number> borrowed = new XYChart.Series<>();
            borrowed.setName("Lượt mượn");
            XYChart.Series<String, Number> returned = new XYChart.Series<>();
            returned.setName("Lượt trả");
            for (MonthlyStat stat : snapshot.monthlyStats()) {
                borrowed.getData().add(new XYChart.Data<>(stat.label(), stat.borrowed()));
                returned.getData().add(new XYChart.Data<>(stat.label(), stat.returned()));
            }
            barChartBorrowReturn.getData().add(borrowed);
            barChartBorrowReturn.getData().add(returned);

            ObservableList<PieChart.Data> pieValues = FXCollections.observableArrayList();
            for (CategoryStat category : snapshot.categoryStats()) {
                pieValues.add(new PieChart.Data(category.name() + " (" + category.count() + ")", category.count()));
            }
            pieChartCategories.setData(pieValues);

            masterActivities.setAll(snapshot.activities());
        }, this::showDatabaseError);
    }

    private DashboardSnapshot fetchDashboardSnapshot() throws SQLException {
        try (Connection connection = Database.configuredConnection()) {
            long totalBooks = count(connection, "SELECT COUNT(*) FROM books WHERE is_active = TRUE");
            long totalReaders = count(connection, "SELECT COUNT(*) FROM readers WHERE is_active = TRUE");
            long borrowing = count(connection, "SELECT COUNT(*) FROM loans WHERE status <> 'RETURNED'");
            long overdue = count(connection,
                    "SELECT COUNT(*) FROM loans WHERE status <> 'RETURNED' AND due_at < CURDATE()");

            List<MonthlyStat> monthlyStats = new ArrayList<>();
            LocalDate firstMonth = YearMonth.now().minusMonths(5).atDay(1);
            for (int i = 0; i < 6; i++) {
                LocalDate start = firstMonth.plusMonths(i);
                LocalDate end = start.plusMonths(1);
                String label = YearMonth.from(start).format(MONTH_LABEL);
                long borrowedCount = countByDate(connection,
                        "SELECT COUNT(*) FROM loans WHERE borrowed_at >= ? AND borrowed_at < ?", start, end);
                long returnedCount = countByDate(connection,
                        "SELECT COUNT(DISTINCT loan_id) FROM loan_items WHERE returned_at >= ? AND returned_at < ?", start, end);
                monthlyStats.add(new MonthlyStat(label, borrowedCount, returnedCount));
            }

            List<CategoryStat> categoryStats = new ArrayList<>();
            String categorySql = "SELECT c.name, COUNT(b.book_id) AS book_count FROM categories c "
                    + "LEFT JOIN books b ON b.category_id = c.category_id AND b.is_active = TRUE "
                    + "WHERE c.is_active = TRUE GROUP BY c.category_id, c.name ORDER BY book_count DESC";
            try (PreparedStatement statement = connection.prepareStatement(categorySql);
                 ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    long count = result.getLong("book_count");
                    if (count > 0) categoryStats.add(new CategoryStat(result.getString("name"), count));
                }
            }

            List<RecentActivity> activities = new ArrayList<>();
            String recentSql = """
                SELECT l.loan_id, r.full_name, b.title, l.borrowed_at, l.due_at,
                       CASE WHEN l.status = 'RETURNED' THEN 'Đã trả'
                            WHEN l.due_at < CURDATE() THEN 'Quá hạn' ELSE 'Đang mượn' END AS display_status
                FROM loans l JOIN readers r ON r.reader_id = l.reader_id
                JOIN loan_items i ON i.loan_id = l.loan_id JOIN books b ON b.book_id = i.book_id
                ORDER BY l.loan_id DESC LIMIT 12
                """;
            try (PreparedStatement statement = connection.prepareStatement(recentSql);
                 ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    activities.add(new RecentActivity(
                            "PM-" + result.getLong("loan_id"), result.getString("full_name"), result.getString("title"),
                            result.getDate("borrowed_at").toLocalDate().format(DISPLAY_DATE),
                            result.getDate("due_at").toLocalDate().format(DISPLAY_DATE), result.getString("display_status")));
                }
            }

            return new DashboardSnapshot(totalBooks, totalReaders, borrowing, overdue, monthlyStats, categoryStats, activities);
        }
    }

    private long count(Connection connection, String sql) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            return result.next() ? result.getLong(1) : 0;
        }
    }

    private long countByDate(Connection connection, String sql, LocalDate start, LocalDate end) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setDate(1, Date.valueOf(start));
            statement.setDate(2, Date.valueOf(end));
            try (ResultSet result = statement.executeQuery()) { return result.next() ? result.getLong(1) : 0; }
        }
    }

    private void setupStatusFilter() {
        cmbStatusFilter.setItems(FXCollections.observableArrayList("Tất cả trạng thái", "Đang mượn", "Đã trả", "Quá hạn"));
        cmbStatusFilter.setValue("Tất cả trạng thái");
    }

    private void setupRecentTable() {
        colTicketId.setCellValueFactory(new PropertyValueFactory<>("ticketId"));
        colReaderName.setCellValueFactory(new PropertyValueFactory<>("readerName"));
        colBookTitle.setCellValueFactory(new PropertyValueFactory<>("bookTitle"));
        colBorrowDate.setCellValueFactory(new PropertyValueFactory<>("borrowDate"));
        colDueDate.setCellValueFactory(new PropertyValueFactory<>("dueDate"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        colStatus.setCellFactory(column -> new TableCell<>() {
            @Override protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) { setGraphic(null); setText(null); return; }
                Label badge = new Label(status);
                String base = "-fx-font-size: 11px; -fx-font-weight: bold; -fx-padding: 4 10; -fx-background-radius: 12;";
                badge.setStyle(base + ("Đã trả".equals(status)
                        ? "-fx-background-color: #ECFDF5; -fx-text-fill: #059669;"
                        : "Quá hạn".equals(status) ? "-fx-background-color: #FEF2F2; -fx-text-fill: #DC2626;"
                        : "-fx-background-color: #EFF6FF; -fx-text-fill: #2563EB;"));
                setGraphic(badge);
                setText(null);
            }
        });

        FilteredList<RecentActivity> filtered = new FilteredList<>(masterActivities, row -> true);
        cmbStatusFilter.valueProperty().addListener((observable, oldValue, newValue) -> filtered.setPredicate(row ->
                newValue == null || "Tất cả trạng thái".equals(newValue) || row.getStatus().equals(newValue)));
        tblRecentActivities.setItems(filtered);
    }

    private record MonthlyStat(String label, long borrowed, long returned) { }
    private record CategoryStat(String name, long count) { }
    private record DashboardSnapshot(long totalBooks, long totalReaders, long borrowing, long overdue,
                                     List<MonthlyStat> monthlyStats, List<CategoryStat> categoryStats,
                                     List<RecentActivity> activities) { }

    private void showDatabaseError(Exception exception) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Lỗi tải thống kê");
        alert.setHeaderText(null);
        alert.setContentText(exception.getMessage());
        alert.show();
    }
}
