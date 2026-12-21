package com.library;

import com.library.model.RecentActivity;
import com.library.model.Sach;
import com.library.model.TheLoai;
import com.thuvien.DuLieuDocGia;
import org.example.quanliphieumuon.model.MuonTraItem;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class LibraryCoreUnitTest {

    @Test
    void normalizesSupportedBirthDateFormats() {
        DuLieuDocGia data = new DuLieuDocGia();

        assertEquals("05/01/2004", data.chuanHoaNgaySinh("5-1-2004"));
        assertEquals("15/12/2005", data.chuanHoaNgaySinh("15/12/2005"));
        assertEquals("05/01/2004", data.chuanHoaNgaySinh("2004-01-05"));
        assertEquals("", data.chuanHoaNgaySinh("   "));
        assertEquals("", data.chuanHoaNgaySinh(null));
        assertEquals("khong-hop-le", data.chuanHoaNgaySinh("khong-hop-le"));
    }

    @Test
    void modelDisplayHelpersReturnExpectedLabels() {
        Sach activeBook = new Sach(1, "Java", "Author", 1, "NXB", 2024, 5, 3, "A1", "", true);
        Sach inactiveBook = new Sach(2, "Old", "Author", 1, "NXB", 2020, 1, 0, "A2", "", false);
        assertEquals("Đang sử dụng", activeBook.getTrangThaiText());
        assertEquals("Ngừng sử dụng", inactiveBook.getTrangThaiText());

        TheLoai activeCat = new TheLoai(1, "CNTT", "", true);
        TheLoai inactiveCat = new TheLoai(2, "Khác", "", false);
        assertEquals("Đang sử dụng", activeCat.getTrangThaiText());
        assertEquals("Ngừng sử dụng", inactiveCat.getTrangThaiText());
        assertEquals("CNTT", activeCat.toString());

        LocalDate borrowDate = LocalDate.of(2026, 12, 10);
        LocalDate dueDate = LocalDate.of(2026, 12, 15);
        MuonTraItem item = new MuonTraItem(7, "DG001", "Nguyễn Văn A", "3", "Lập trình Java",
                "0900000000", "012345678901", 2, borrowDate, dueDate, null, "Quá hạn", 1);
        assertEquals(7, item.getMaPhieu());
        assertEquals("Quá hạn", item.getTrangThai());
        assertEquals(1, item.getSoNgayQuaHan());

        RecentActivity activity = new RecentActivity("PM-7", "Nguyễn Văn A", "Lập trình Java",
                "10/12/2026", "15/12/2026", "Quá hạn");
        assertEquals("PM-7", activity.getTicketId());
        assertEquals("Quá hạn", activity.getStatus());
    }

    @Test
    void fxmlAndStylesheetResourcesExistAndFxmlParsesCleanly() throws Exception {
        List<String> resources = List.of(
                "/fxml/login-view.fxml",
                "/css/app.css",
                "/com/library/view/MainLayout.fxml",
                "/com/library/view/DashboardView.fxml",
                "/com/library/view/BookView.fxml",
                "/com/library/view/QuanLySach.fxml",
                "/com/library/view/QuanLyTheLoai.fxml",
                "/com/library/view/ReaderView.fxml",
                "/com/library/view/BorrowReturnView.fxml",
                "/com/library/css/styles.css",
                "/com/library/css/quanlysach.css"
        );
        for (String path : resources) {
            assertNotNull(getClass().getResource(path), "Missing resource: " + path);
        }

        List<String> fxmlFiles = List.of(
                "/fxml/login-view.fxml",
                "/com/library/view/MainLayout.fxml",
                "/com/library/view/DashboardView.fxml",
                "/com/library/view/BookView.fxml",
                "/com/library/view/QuanLySach.fxml",
                "/com/library/view/QuanLyTheLoai.fxml",
                "/com/library/view/ReaderView.fxml",
                "/com/library/view/BorrowReturnView.fxml"
        );
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        for (String fxml : fxmlFiles) {
            try (InputStream in = getClass().getResourceAsStream(fxml)) {
                assertNotNull(in, "Missing FXML stream: " + fxml);
                Document doc = factory.newDocumentBuilder().parse(in);
                assertNotNull(doc.getDocumentElement(), "Empty FXML root: " + fxml);
            }
        }
    }
}
