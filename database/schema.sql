CREATE DATABASE IF NOT EXISTS library_management
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE library_management;

CREATE TABLE IF NOT EXISTS users (
    user_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(60) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    role ENUM('ADMIN', 'LIBRARIAN', 'READER') NOT NULL DEFAULT 'LIBRARIAN',
    phone VARCHAR(255),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS categories (
    category_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(500),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS books (
    book_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    title VARCHAR(200) NOT NULL,
    author VARCHAR(160) NOT NULL,
    publisher VARCHAR(160),
    publication_year SMALLINT,
    category_id BIGINT,
    total_copies INT NOT NULL DEFAULT 1,
    available_copies INT NOT NULL DEFAULT 1,
    shelf_location VARCHAR(50) NOT NULL DEFAULT '',
    description TEXT,
    cover_path VARCHAR(500),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_books_category FOREIGN KEY (category_id)
        REFERENCES categories(category_id) ON UPDATE CASCADE ON DELETE SET NULL,
    CONSTRAINT chk_books_copies CHECK (total_copies >= 0 AND available_copies >= 0 AND available_copies <= total_copies),
    INDEX idx_books_title (title),
    INDEX idx_books_author (author)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS readers (
    reader_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    card_number VARCHAR(30) NOT NULL UNIQUE,
    full_name VARCHAR(120) NOT NULL,
    birth_date DATE,
    phone VARCHAR(255),
    phone_cccd VARCHAR(255),
    user_id BIGINT NULL UNIQUE,
    address VARCHAR(300),
    membership_status VARCHAR(30) NOT NULL DEFAULT 'Đang hoạt động',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_readers_name (full_name)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS loans (
    loan_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    reader_id BIGINT NOT NULL,
    created_by BIGINT NOT NULL,
    borrowed_at DATE NOT NULL,
    due_at DATE NOT NULL,
    status ENUM('OPEN', 'RETURNED', 'OVERDUE') NOT NULL DEFAULT 'OPEN',
    note VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_loans_reader FOREIGN KEY (reader_id)
        REFERENCES readers(reader_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_loans_user FOREIGN KEY (created_by)
        REFERENCES users(user_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_loan_dates CHECK (due_at >= borrowed_at),
    INDEX idx_loans_reader_status (reader_id, status),
    INDEX idx_loans_due (due_at)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS loan_items (
    loan_item_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    loan_id BIGINT NOT NULL,
    book_id BIGINT NOT NULL,
    quantity INT NOT NULL DEFAULT 1,
    returned_quantity INT NOT NULL DEFAULT 0,
    returned_at DATE,
    CONSTRAINT fk_items_loan FOREIGN KEY (loan_id)
        REFERENCES loans(loan_id) ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_items_book FOREIGN KEY (book_id)
        REFERENCES books(book_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT uq_loan_book UNIQUE (loan_id, book_id),
    CONSTRAINT chk_item_quantities CHECK (quantity > 0 AND returned_quantity >= 0 AND returned_quantity <= quantity)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS loan_copy_tickets (
    ticket_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    loan_item_id BIGINT NOT NULL,
    copy_number INT NOT NULL,
    returned_at DATE NULL,
    CONSTRAINT fk_copy_ticket_item FOREIGN KEY (loan_item_id) REFERENCES loan_items(loan_item_id) ON UPDATE CASCADE ON DELETE CASCADE,
    UNIQUE KEY uq_copy_ticket (loan_item_id, copy_number)
) ENGINE=InnoDB;

-- Compatibility views used by the book and category module contributed by member 3.
CREATE OR REPLACE VIEW the_loai AS
SELECT category_id AS ma_the_loai, name AS ten_the_loai, description AS mo_ta,
       is_active AS trang_thai, created_at AS ngay_tao
FROM categories;

CREATE OR REPLACE VIEW sach AS
SELECT book_id AS ma_sach, title AS ten_sach, author AS tac_gia,
       category_id AS ma_the_loai, publisher AS nha_xuat_ban,
       publication_year AS nam_xuat_ban, total_copies AS so_luong_tong,
       available_copies AS so_luong_con, shelf_location AS vi_tri_ke,
       description AS mo_ta, cover_path AS cover_path, is_active AS trang_thai, updated_at AS ngay_cap_nhat
FROM books;
