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
        String sql = "SELECT card_number, full_name, birth_date, phone, email, membership_status "
                + "FROM readers" + (filter ? " WHERE card_number LIKE ? OR full_name LIKE ? OR phone LIKE ? OR email LIKE ? OR membership_status LIKE ?" : "")
                + " ORDER BY card_number";
        try (Connection connection = KetNoiCSDL.layKetNoi();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (filter) {
                String pattern = "%" + keyword.trim() + "%";
                for (int i = 1; i <= 5; i++) statement.setString(i, pattern);
            }
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    Date birthDate = result.getDate("birth_date");
                    readers.add(new DocGia(
                            result.getString("card_number"), result.getString("full_name"),
                            birthDate == null ? "" : birthDate.toLocalDate().format(DISPLAY_DATE),
                            result.getString("phone"), result.getString("email"),
                            result.getString("membership_status")
                    ));
                }
            }
        } catch (SQLException exception) {
            loiCuoi = message(exception);
        }
        return readers;
    }

    public boolean themDocGia(DocGia reader) {
        String sql = "INSERT INTO readers (card_number, full_name, birth_date, phone, email, membership_status, is_active) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        return execute(sql, statement -> {
            statement.setString(1, reader.getMaDocGia().trim());
            statement.setString(2, reader.getHoTen().trim());
            setBirthDate(statement, 3, reader.getNgaySinh());
            statement.setString(4, emptyToNull(reader.getSoDienThoai()));
            statement.setString(5, emptyToNull(reader.getEmail()));
            String status = normalizedStatus(reader.getTrangThai());
            statement.setString(6, status);
            statement.setBoolean(7, "Đang hoạt động".equals(status));
        });
    }

    public boolean capNhatDocGia(DocGia reader) {
        String sql = "UPDATE readers SET full_name = ?, birth_date = ?, phone = ?, email = ?, "
                + "membership_status = ?, is_active = ? WHERE card_number = ?";
        return execute(sql, statement -> {
            statement.setString(1, reader.getHoTen().trim());
            setBirthDate(statement, 2, reader.getNgaySinh());
            statement.setString(3, emptyToNull(reader.getSoDienThoai()));
            statement.setString(4, emptyToNull(reader.getEmail()));
            String status = normalizedStatus(reader.getTrangThai());
            statement.setString(5, status);
            statement.setBoolean(6, "Đang hoạt động".equals(status));
            statement.setString(7, reader.getMaDocGia().trim());
        });
    }

    public boolean xoaDocGia(String cardNumber) {
        return execute("DELETE FROM readers WHERE card_number = ?", statement -> statement.setString(1, cardNumber));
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
