# Phần mềm quản lý thư viện

Dự án Java 21 + JavaFX 21 + Maven + JDBC + MySQL. Mã nguồn theo cấu trúc Maven để các thành viên mở chung bằng IntelliJ IDEA.

## Chuẩn bị database

1. Mở MySQL Workbench hoặc MySQL client.
2. Với database mới, chạy `database/schema.sql`. Nếu đã tạo database bằng bản schema cũ, chạy `database/migrate-integration.sql` để thêm các cột mới và view tương thích. Script an toàn khi chạy lại.
3. Sao chép `config/application.properties.example` thành `config/application.properties`.
4. Điền mật khẩu MySQL của máy bạn vào `db.password`. Đặt mật khẩu riêng cho `admin.initial-password`.

Không đưa `config/application.properties` lên GitHub vì trong đó có mật khẩu database. Mỗi thành viên tạo bản riêng trên máy của mình.

## Chạy ứng dụng

Mở thư mục này bằng IntelliJ IDEA, chọn **Load Maven Changes**, rồi chạy `vn.library.app.LibraryApplication` hoặc chạy Maven goal `javafx:run`.

Ứng dụng kiểm tra kết nối MySQL khi mở. Nếu bảng `users` chưa có tài khoản nào và `admin.initial-password` đã được đặt, ứng dụng tạo tài khoản quản trị đầu tiên bằng BCrypt. Đăng nhập bằng `admin.username` và mật khẩu vừa đặt. Khi đã có tài khoản, ứng dụng không tự tạo lại tài khoản quản trị.

Sau khi đăng nhập, menu mở trang thống kê, quản lý sách và thể loại, quản lý độc giả, và lập/trả phiếu mượn. Dữ liệu các màn hình dùng chung cấu hình MySQL trong `config/application.properties`.

Nếu không khởi động được, ứng dụng sẽ chỉ rõ các bước kiểm tra thường gặp: bật MySQL, kiểm tra tài khoản trong `config/application.properties`, hoặc tạo/cập nhật schema bằng một trong hai script trên. Chi tiết kỹ thuật được ghi trong cửa sổ **Run** của IntelliJ IDEA.

## Kiểm thử tự động

Chạy kiểm thử đơn vị bằng Maven (không yêu cầu bật MySQL):

```bash
mvn test
```

Hoặc chạy trong IntelliJ IDEA qua tab **Maven → Lifecycle → test**.

## Các thành viên

- Thành viên 1: database, kết nối JDBC, đăng nhập và tích hợp.
- Thành viên 2: giao diện JavaFX; chỉnh `src/main/resources/com/library/view` và CSS.
- Thành viên 3: chức năng sách và thể loại.
- Thành viên 4: chức năng độc giả; màn hình đã được chuyển vào JavaFX shell chung.
- Thành viên 5: chức năng mượn, trả và theo dõi quá hạn.

## Làm việc nhóm với GitHub

- Mỗi người tạo nhánh riêng, ví dụ `feature/books`, `feature/readers`, `feature/loans`.
- Commit các thay đổi nhỏ với thông điệp rõ nghĩa.
- Mở Pull Request vào `main`, nhờ trưởng nhóm xem trước khi gộp.
- Không commit mật khẩu, file `config/application.properties` hoặc thư mục `target/`.

Các file tích hợp có một số adapter để dùng chung `library_management`; không chạy riêng những Maven project hoặc script SQL cũ ở repo module thành viên.
