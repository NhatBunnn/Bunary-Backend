-- ============================================================
-- SQL Schema Migration: Crystal Balance, Crystal Packages,
-- Payment Orders, and Crystal Transactions
-- ============================================================

-- 1. Thêm cột số dư Crystal vào bảng users hiện có
ALTER TABLE users 
ADD COLUMN crystal_balance BIGINT NOT NULL DEFAULT 0;

-- 2. Bảng các gói nạp Crystal
CREATE TABLE crystal_packages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    crystal_amount INT NOT NULL,
    price BIGINT NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- 3. Bảng đơn hàng thanh toán
CREATE TABLE payment_orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_code VARCHAR(50) NOT NULL UNIQUE,
    user_id BINARY(16) NOT NULL,
    package_id BIGINT NOT NULL,
    amount BIGINT NOT NULL,
    crystal_amount INT NOT NULL,
    status VARCHAR(20) NOT NULL,
    gateway VARCHAR(30) NOT NULL,
    gateway_transaction_no VARCHAR(100) NULL,
    bank_code VARCHAR(30) NULL,
    response_code VARCHAR(10) NULL,
    paid_at TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_payment_order_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_payment_order_package FOREIGN KEY (package_id) REFERENCES crystal_packages(id) ON DELETE RESTRICT,
    INDEX idx_order_code (order_code),
    INDEX idx_user_status (user_id, status)
);

-- 4. Bảng lịch sử biến động Crystal
CREATE TABLE crystal_transactions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BINARY(16) NOT NULL,
    amount INT NOT NULL,
    balance_after BIGINT NOT NULL,
    type VARCHAR(30) NOT NULL,
    reference_id VARCHAR(100) NULL,
    description VARCHAR(255) NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_crystal_tx_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_crystal_tx_user (user_id, created_at)
);

-- 5. Dữ liệu mẫu để test
INSERT INTO crystal_packages (name, crystal_amount, price, is_active) VALUES
('Gói Khởi Đầu', 100, 20000, TRUE),
('Gói Phổ Biến', 550, 100000, TRUE),
('Gói Chuyên Sâu', 1200, 200000, TRUE);
