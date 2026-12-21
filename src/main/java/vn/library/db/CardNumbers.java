package vn.library.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

/** Sinh mã thẻ độc giả, dùng chung cho đăng ký tài khoản và lập phiếu mượn. */
public final class CardNumbers {
    private CardNumbers() { }

    /** Mã tạm (16 ký tự) dùng trước khi biết reader_id. */
    public static String temporary() {
        return "T" + UUID.randomUUID().toString().replace("-", "").substring(0, 15);
    }

    /** Mã DGxxxxxx đầu tiên chưa được dùng, tính từ số start. */
    public static String next(Connection connection, long start) throws SQLException {
        try (PreparedStatement check = connection.prepareStatement("SELECT 1 FROM readers WHERE card_number = ?")) {
            for (long number = start; ; number++) {
                String card = "DG" + String.format("%06d", number);
                check.setString(1, card);
                try (ResultSet result = check.executeQuery()) {
                    if (!result.next()) return card;
                }
            }
        }
    }
}
