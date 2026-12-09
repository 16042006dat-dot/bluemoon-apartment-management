-- =====================================================================
-- BlueMoon Apartment Management - Khởi tạo cơ sở dữ liệu
-- Giai đoạn 1 - Bước 1.1: Tạo các bảng cơ bản
-- Lưu ý: mọi cột tiền đều dùng DECIMAL để tránh sai số làm tròn.
-- =====================================================================

CREATE DATABASE IF NOT EXISTS bluemoon_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE bluemoon_db;

-- ---------------------------------------------------------------------
-- Bảng căn hộ
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS apartments (
    id                BIGINT        NOT NULL AUTO_INCREMENT,
    apartment_code    VARCHAR(20)   NOT NULL,              -- VD: A1201 (tầng 12, căn 01)
    floor             INT           NOT NULL,
    area              DECIMAL(10,2) NOT NULL,              -- Diện tích (m2)
    owner_name        VARCHAR(100)  NULL,                  -- Tên chủ hộ
    phone_number      VARCHAR(20)   NULL,
    number_of_members INT           NOT NULL DEFAULT 0,    -- Số nhân khẩu
    status            VARCHAR(20)   NOT NULL DEFAULT 'EMPTY', -- EMPTY / OCCUPIED
    created_at        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        DATETIME      NULL ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_apartments_code UNIQUE (apartment_code)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Bảng loại phí (Phí dịch vụ, Phí quản lý, Quỹ từ thiện...)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS fee_types (
    id                 BIGINT        NOT NULL AUTO_INCREMENT,
    name               VARCHAR(100)  NOT NULL,
    description        VARCHAR(255)  NULL,
    unit_price         DECIMAL(15,2) NOT NULL DEFAULT 0,          -- Đơn giá
    calculation_method VARCHAR(20)   NOT NULL DEFAULT 'PER_M2',   -- PER_M2 / FIXED / VOLUNTARY / PER_VEHICLE
    is_mandatory       BOOLEAN       NOT NULL DEFAULT TRUE,       -- FALSE = khoản tự nguyện
    created_at         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_fee_types_name UNIQUE (name)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Bảng đợt thu (VD: Tháng 12/2026)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS fee_periods (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(100) NOT NULL,
    start_date  DATE         NOT NULL,
    end_date    DATE         NOT NULL,
    description VARCHAR(255) NULL,
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_fee_periods_name UNIQUE (name),
    CONSTRAINT ck_fee_periods_dates CHECK (end_date >= start_date)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Bảng phiếu thu: mỗi căn hộ - mỗi loại phí - mỗi đợt thu có 1 phiếu
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS payments (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    apartment_id  BIGINT        NOT NULL,
    fee_type_id   BIGINT        NOT NULL,
    fee_period_id BIGINT        NOT NULL,
    amount_due    DECIMAL(15,2) NOT NULL DEFAULT 0,   -- Số tiền phải nộp (Diện tích x Đơn giá)
    amount_paid   DECIMAL(15,2) NOT NULL DEFAULT 0,   -- Số tiền thực nộp
    status        VARCHAR(20)   NOT NULL DEFAULT 'UNPAID', -- UNPAID / PAID
    payment_date  DATETIME      NULL,                 -- Ngày nộp
    collected_by  VARCHAR(100)  NULL,                 -- Người thu
    note          VARCHAR(255)  NULL,
    created_at    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_payments_apartment_fee_period UNIQUE (apartment_id, fee_type_id, fee_period_id),
    CONSTRAINT fk_payments_apartment  FOREIGN KEY (apartment_id)  REFERENCES apartments (id)  ON DELETE CASCADE,
    CONSTRAINT fk_payments_fee_type   FOREIGN KEY (fee_type_id)   REFERENCES fee_types (id),
    CONSTRAINT fk_payments_fee_period FOREIGN KEY (fee_period_id) REFERENCES fee_periods (id),
    INDEX idx_payments_status (status),
    INDEX idx_payments_period (fee_period_id)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Giai đoạn 5 - Bước 5.1: Bảng tài khoản đăng nhập
-- Mật khẩu lưu dạng BCrypt, KHÔNG lưu mật khẩu gốc.
-- Tài khoản ADMIN đầu tiên do Backend tự tạo từ biến môi trường (file .env),
-- không ghi mật khẩu vào file này.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    username     VARCHAR(50)  NOT NULL,
    password     VARCHAR(100) NOT NULL,                -- BCrypt hash
    full_name    VARCHAR(100) NULL,
    email        VARCHAR(100) NULL,
    role         VARCHAR(20)  NOT NULL DEFAULT 'USER', -- ADMIN / USER
    apartment_id BIGINT       NULL,                    -- Căn hộ của cư dân (USER), NULL với ADMIN
    enabled      BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT fk_users_apartment FOREIGN KEY (apartment_id) REFERENCES apartments (id) ON DELETE SET NULL
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Bảng cư dân / nhân khẩu (quản lý chủ hộ, nhân khẩu, tạm trú, tạm vắng)
-- Khác với bảng users: residents lưu MỌI người sống trong căn hộ (kể cả trẻ em,
-- người không có tài khoản). Chủ hộ là người có relation = 'Chủ hộ'.
-- users chỉ lưu người có tài khoản đăng nhập (role USER + apartment_id).
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS residents (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    apartment_id BIGINT       NOT NULL,
    full_name    VARCHAR(100) NOT NULL,
    dob          DATE         NULL,                          -- Ngày sinh
    id_card      VARCHAR(20)  NULL,                          -- Số CCCD/CMND
    relation     VARCHAR(30)  NOT NULL,                      -- Quan hệ với chủ hộ (Chủ hộ, Vợ, Chồng, Con, Bố, Mẹ...)
    status       VARCHAR(20)  NOT NULL DEFAULT 'RESIDENT',   -- RESIDENT (Thường trú) / TEMP_AWAY (Tạm vắng) / TEMP_RESIDENT (Tạm trú)
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_residents_apartment FOREIGN KEY (apartment_id) REFERENCES apartments (id) ON DELETE CASCADE,
    INDEX idx_residents_apartment (apartment_id)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Giai đoạn 6 - Bước 6.3 (v2.0): Bảng xe gửi của căn hộ
-- Phí gửi xe / tháng: xe máy 70.000đ, ô tô 1.200.000đ (chỉ tính xe đang gửi).
-- Loại phí có calculation_method = 'PER_VEHICLE' sẽ tính tiền theo bảng này.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS vehicles (
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    apartment_id  BIGINT      NOT NULL,
    license_plate VARCHAR(20) NOT NULL,                -- Biển số, viết hoa, không trùng
    vehicle_type  VARCHAR(20) NOT NULL,                -- MOTORBIKE / CAR
    brand         VARCHAR(50) NULL,
    active        BOOLEAN     NOT NULL DEFAULT TRUE,   -- FALSE = đã ngừng gửi
    created_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_vehicles_license_plate UNIQUE (license_plate),
    CONSTRAINT fk_vehicles_apartment FOREIGN KEY (apartment_id) REFERENCES apartments (id),
    INDEX idx_vehicles_apartment (apartment_id)
) ENGINE = InnoDB;
