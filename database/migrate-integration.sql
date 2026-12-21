-- Safe to rerun on an existing library_management database.
USE library_management;

SET @table_name = 'books';
SET @column_name = 'shelf_location';
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = @table_name AND column_name = @column_name) = 0,
    'ALTER TABLE books ADD COLUMN shelf_location VARCHAR(50) NOT NULL DEFAULT ''''', 'SELECT 1');
PREPARE integration_stmt FROM @ddl; EXECUTE integration_stmt; DEALLOCATE PREPARE integration_stmt;

SET @column_name = 'description';
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = @table_name AND column_name = @column_name) = 0,
    'ALTER TABLE books ADD COLUMN description TEXT NULL', 'SELECT 1');
PREPARE integration_stmt FROM @ddl; EXECUTE integration_stmt; DEALLOCATE PREPARE integration_stmt;


SET @column_name = 'cover_path';
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = @table_name AND column_name = @column_name) = 0,
    'ALTER TABLE books ADD COLUMN cover_path VARCHAR(500) NULL', 'SELECT 1');
PREPARE integration_stmt FROM @ddl; EXECUTE integration_stmt; DEALLOCATE PREPARE integration_stmt;

SET @column_name = 'updated_at';
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = @table_name AND column_name = @column_name) = 0,
    'ALTER TABLE books ADD COLUMN updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP', 'SELECT 1');
PREPARE integration_stmt FROM @ddl; EXECUTE integration_stmt; DEALLOCATE PREPARE integration_stmt;

SET @table_name = 'readers';
SET @column_name = 'birth_date';
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = @table_name AND column_name = @column_name) = 0,
    'ALTER TABLE readers ADD COLUMN birth_date DATE NULL', 'SELECT 1');
PREPARE integration_stmt FROM @ddl; EXECUTE integration_stmt; DEALLOCATE PREPARE integration_stmt;

SET @column_name = 'membership_status';
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = @table_name AND column_name = @column_name) = 0,
    'ALTER TABLE readers ADD COLUMN membership_status VARCHAR(30) NOT NULL DEFAULT ''Đang hoạt động''', 'SELECT 1');
PREPARE integration_stmt FROM @ddl; EXECUTE integration_stmt; DEALLOCATE PREPARE integration_stmt;

SET @table_name = 'loan_items';
SET @column_name = 'returned_at';
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = @table_name AND column_name = @column_name) = 0,
    'ALTER TABLE loan_items ADD COLUMN returned_at DATE NULL', 'SELECT 1');
PREPARE integration_stmt FROM @ddl; EXECUTE integration_stmt; DEALLOCATE PREPARE integration_stmt;

SET @table_name = 'categories';
SET @column_name = 'created_at';
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = @table_name AND column_name = @column_name) = 0,
    'ALTER TABLE categories ADD COLUMN created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP', 'SELECT 1');
PREPARE integration_stmt FROM @ddl; EXECUTE integration_stmt; DEALLOCATE PREPARE integration_stmt;

CREATE OR REPLACE VIEW the_loai AS
SELECT category_id AS ma_the_loai, name AS ten_the_loai, description AS mo_ta,
       is_active AS trang_thai, created_at AS ngay_tao
FROM categories;

CREATE OR REPLACE VIEW sach AS
SELECT book_id AS ma_sach, title AS ten_sach, author AS tac_gia,
       category_id AS ma_the_loai, publisher AS nha_xuat_ban,
       publication_year AS nam_xuat_ban, total_copies AS so_luong_tong,
       available_copies AS so_luong_con, shelf_location AS vi_tri_ke,
       description AS mo_ta, cover_path AS cover_path,
       is_active AS trang_thai, updated_at AS ngay_cap_nhat
FROM books;

-- Idempotent migration: remove legacy ISBN and email columns when present.
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'books' AND column_name = 'isbn') > 0,
    'ALTER TABLE books DROP COLUMN isbn', 'SELECT 1');
PREPARE integration_stmt FROM @ddl; EXECUTE integration_stmt; DEALLOCATE PREPARE integration_stmt;

SET @ddl = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'readers' AND column_name = 'email') > 0,
    'ALTER TABLE readers DROP COLUMN email', 'SELECT 1');
PREPARE integration_stmt FROM @ddl; EXECUTE integration_stmt; DEALLOCATE PREPARE integration_stmt;

SET @ddl = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'users' AND column_name = 'email') > 0,
    'ALTER TABLE users DROP COLUMN email', 'SELECT 1');
PREPARE integration_stmt FROM @ddl; EXECUTE integration_stmt; DEALLOCATE PREPARE integration_stmt;

SET @ddl = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'readers' AND column_name = 'phone_cccd') = 0,
    'ALTER TABLE readers ADD COLUMN phone_cccd VARCHAR(20) NULL', 'SELECT 1');
PREPARE integration_stmt FROM @ddl; EXECUTE integration_stmt; DEALLOCATE PREPARE integration_stmt;

SET @ddl = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'readers' AND column_name = 'user_id') = 0,
    'ALTER TABLE readers ADD COLUMN user_id BIGINT NULL UNIQUE', 'SELECT 1');
PREPARE integration_stmt FROM @ddl; EXECUTE integration_stmt; DEALLOCATE PREPARE integration_stmt;

SET @ddl = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'users' AND column_name = 'phone') = 0,
    'ALTER TABLE users ADD COLUMN phone VARCHAR(25) NULL', 'SELECT 1');
PREPARE integration_stmt FROM @ddl; EXECUTE integration_stmt; DEALLOCATE PREPARE integration_stmt;

INSERT INTO readers (card_number, full_name, phone, user_id, membership_status, is_active)
SELECT CONCAT('DG', LPAD(u.user_id, 6, '0')), u.full_name, u.phone, u.user_id, 'Đang hoạt động', TRUE
FROM users u LEFT JOIN readers r ON r.user_id = u.user_id
WHERE u.role = 'READER' AND r.reader_id IS NULL;
