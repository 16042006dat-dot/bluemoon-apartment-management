-- =====================================================================
-- BlueMoon - cấu trúc Database (MySQL 8).
-- Backend tự chạy file này mỗi lần khởi động (spring.sql.init.mode=always),
-- sau đó Hibernate chỉ KIỂM TRA entity có khớp bảng không (ddl-auto=validate).
-- Muốn đổi cấu trúc bảng: sửa file này VÀ entity tương ứng.
-- fee_periods, bills, vehicles được XÓA MỀM (deleted_at), không xóa dòng khỏi DB. payments không bao giờ bị xóa.
-- =====================================================================

-- Căn hộ. owner_name, number_of_members, status được tự cập nhật theo bảng residents.
CREATE TABLE IF NOT EXISTS apartments (
    id                BIGINT        NOT NULL AUTO_INCREMENT,
    apartment_code    VARCHAR(20)   NOT NULL,
    floor             INT           NOT NULL,
    area              DECIMAL(10,2) NOT NULL,
    owner_name        VARCHAR(100)  NULL,
    phone_number      VARCHAR(20)   NULL,
    number_of_members INT           NOT NULL DEFAULT 0,
    status            VARCHAR(20)   NOT NULL DEFAULT 'EMPTY', -- EMPTY / OCCUPIED
    created_at        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        DATETIME      NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_apartments_code UNIQUE (apartment_code)
) ENGINE = InnoDB;

-- Nhân khẩu: mọi người sống trong căn hộ, kể cả người không có tài khoản.
CREATE TABLE IF NOT EXISTS residents (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    apartment_id    BIGINT       NOT NULL,
    full_name       VARCHAR(100) NOT NULL,
    gender          VARCHAR(10)  NULL,
    dob             DATE         NULL,
    id_card         VARCHAR(20)  NULL,                        -- CCCD/CMND
    relation        VARCHAR(30)  NOT NULL,                    -- Chủ hộ, Vợ, Chồng, Con...
    status          VARCHAR(20)  NOT NULL DEFAULT 'RESIDENT', -- RESIDENT / TEMP_AWAY / TEMP_RESIDENT
    temp_start_date DATE         NULL,
    temp_end_date   DATE         NULL,
    temp_note       VARCHAR(255) NULL,
    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_residents_apartment FOREIGN KEY (apartment_id) REFERENCES apartments (id) ON DELETE CASCADE
) ENGINE = InnoDB;

-- Tài khoản đăng nhập. Không ghi mật khẩu thật vào file này.
CREATE TABLE IF NOT EXISTS users (
    id                 BIGINT       NOT NULL AUTO_INCREMENT,
    username           VARCHAR(50)  NOT NULL,
    password           VARCHAR(100) NOT NULL,                -- BCrypt, không ai xem lại được
    full_name          VARCHAR(100) NULL,
    email              VARCHAR(100) NULL,
    id_card            VARCHAR(20)  NULL,                    -- CCCD/CMND cá nhân
    gender             VARCHAR(10)  NULL,                    -- Nam / Nữ / Khác
    avatar_url         VARCHAR(255) NULL,                    -- Đường dẫn ảnh đại diện (/images/avatars/...)
    role               VARCHAR(20)  NOT NULL DEFAULT 'USER', -- ADMIN / ACCOUNTANT / USER
    apartment_id       BIGINT       NULL,                    -- Căn hộ của cư dân (USER)
    enabled            BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT fk_users_apartment FOREIGN KEY (apartment_id) REFERENCES apartments (id) ON DELETE SET NULL
) ENGINE = InnoDB;

-- Loại phí (danh mục khoản thu).
-- "Phí gửi xe máy" (70.000đ) và "Phí gửi ô tô" (1.200.000đ) do FeeTypeSeeder thêm sẵn:
-- cách tính FIXED + vehicle_type -> tiền = số xe đang gửi của loại đó x đơn giá.
CREATE TABLE IF NOT EXISTS fee_types (
    id                 BIGINT        NOT NULL AUTO_INCREMENT,
    name               VARCHAR(100)  NOT NULL,
    description        VARCHAR(255)  NULL,
    unit_price         DECIMAL(15,2) NOT NULL DEFAULT 0,
    calculation_method VARCHAR(20)   NOT NULL DEFAULT 'PER_M2', -- PER_M2 / FIXED / VOLUNTARY
    vehicle_type       VARCHAR(20)   NULL,                      -- MOTORBIKE / CAR, NULL = không phải phí gửi xe
    is_mandatory       BOOLEAN       NOT NULL DEFAULT TRUE,     -- FALSE = khoản tự nguyện
    created_at         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_fee_types_name UNIQUE (name)
) ENGINE = InnoDB;

-- Đợt thu: 1 loại phí trong 1 kỳ, VD "Tháng 12/2026" của "Phí dịch vụ".
CREATE TABLE IF NOT EXISTS fee_periods (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    fee_type_id BIGINT        NOT NULL,
    name        VARCHAR(100)  NOT NULL,
    unit_price  DECIMAL(15,2) NOT NULL,   -- Đơn giá áp dụng cho riêng đợt này
    start_date  DATE          NOT NULL,
    end_date    DATE          NOT NULL,
    description VARCHAR(255)  NULL,
    created_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at    DATETIME      NULL,                     -- NULL = đang dùng, có giá trị = đã xóa mềm
    deleted_by    BIGINT        NULL,                     -- Tài khoản đã xóa
    deleted_key   BIGINT        NOT NULL DEFAULT 0,       -- 0 = đang dùng, = id khi đã xóa: để UNIQUE chỉ tính dòng đang dùng
    PRIMARY KEY (id),
    CONSTRAINT uk_fee_periods_type_name UNIQUE (fee_type_id, name, deleted_key),
    CONSTRAINT fk_fee_periods_deleted_by FOREIGN KEY (deleted_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT fk_fee_periods_fee_type FOREIGN KEY (fee_type_id) REFERENCES fee_types (id)
) ENGINE = InnoDB;

-- Hóa đơn của từng căn hộ trong từng đợt thu.
CREATE TABLE IF NOT EXISTS bills (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    apartment_id  BIGINT        NOT NULL,
    fee_period_id BIGINT        NOT NULL,
    quantity      DECIMAL(10,2) NULL,                     -- Số m2 / số xe / 1 hộ; NULL = tự nguyện
    amount_due    DECIMAL(15,2) NULL,                     -- NULL = khoản tự nguyện, hộ tự quyết số tiền
    amount_paid   DECIMAL(15,2) NOT NULL DEFAULT 0,       -- Tổng các lần nộp trong bảng payments
    status        VARCHAR(20)   NOT NULL DEFAULT 'UNPAID', -- UNPAID / PARTIAL / PAID
    note                     VARCHAR(500)  NULL,                     -- Lý do hóa đơn thay đổi (đổi xe, truy thu, hoàn tiền)
    payment_proof_url        VARCHAR(255)  NULL,                     -- Đường dẫn ảnh chứng từ chuyển khoản (/images/payment-proofs/...)
    payment_proof_uploaded_at DATETIME     NULL,                     -- Thời điểm cư dân tải ảnh chuyển khoản
    created_at               DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at    DATETIME      NULL,                     -- NULL = đang dùng, có giá trị = đã xóa mềm
    deleted_by    BIGINT        NULL,                     -- Tài khoản đã xóa
    deleted_key   BIGINT        NOT NULL DEFAULT 0,       -- 0 = đang dùng, = id khi đã xóa: để UNIQUE chỉ tính dòng đang dùng
    PRIMARY KEY (id),
    CONSTRAINT uk_bills_apartment_period UNIQUE (apartment_id, fee_period_id, deleted_key),
    CONSTRAINT fk_bills_deleted_by FOREIGN KEY (deleted_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT fk_bills_apartment FOREIGN KEY (apartment_id) REFERENCES apartments (id),
    CONSTRAINT fk_bills_fee_period FOREIGN KEY (fee_period_id) REFERENCES fee_periods (id)
) ENGINE = InnoDB;

-- Xe gửi của căn hộ. Đứng sau bảng bills vì có khóa ngoại tới bills.
CREATE TABLE IF NOT EXISTS vehicles (
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    apartment_id  BIGINT      NOT NULL,
    license_plate VARCHAR(20) NOT NULL,
    vehicle_type  VARCHAR(20) NOT NULL,              -- MOTORBIKE / CAR
    brand         VARCHAR(50) NULL,
    active        BOOLEAN     NOT NULL DEFAULT TRUE, -- FALSE = đã ngừng gửi, không tính phí
    covering_bill_id BIGINT   NULL,                  -- Xe đổi loại sau khi đã nộp tiền: vẫn tính trên hóa đơn này đến hết đợt
    created_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at    DATETIME      NULL,                     -- NULL = đang dùng, có giá trị = đã xóa mềm
    deleted_by    BIGINT        NULL,                     -- Tài khoản đã xóa
    deleted_key   BIGINT        NOT NULL DEFAULT 0,       -- 0 = đang dùng, = id khi đã xóa: để UNIQUE chỉ tính dòng đang dùng
    PRIMARY KEY (id),
    CONSTRAINT uk_vehicles_license_plate UNIQUE (license_plate, deleted_key),
    CONSTRAINT fk_vehicles_deleted_by FOREIGN KEY (deleted_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT fk_vehicles_apartment FOREIGN KEY (apartment_id) REFERENCES apartments (id),
    CONSTRAINT fk_vehicles_covering_bill FOREIGN KEY (covering_bill_id) REFERENCES bills (id) ON DELETE SET NULL
) ENGINE = InnoDB;

-- Lịch sử thanh toán: 1 hóa đơn có thể nộp nhiều lần. Hoàn tiền = thêm 1 dòng số tiền âm, không sửa / xóa dòng cũ.
CREATE TABLE IF NOT EXISTS payments (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    bill_id      BIGINT        NOT NULL,
    amount_paid  DECIMAL(15,2) NOT NULL,
    payment_date DATE          NOT NULL,
    collector_id BIGINT        NOT NULL,   -- Tài khoản đã thu tiền
    note         VARCHAR(255)  NULL,
    created_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_payments_bill FOREIGN KEY (bill_id) REFERENCES bills (id),
    CONSTRAINT fk_payments_collector FOREIGN KEY (collector_id) REFERENCES users (id)
) ENGINE = InnoDB;

-- Nhật ký thao tác hệ thống.
CREATE TABLE IF NOT EXISTS activity_logs (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    username    VARCHAR(50)  NOT NULL,
    action      VARCHAR(50)  NOT NULL,
    target_type VARCHAR(50)  NOT NULL,
    description VARCHAR(255) NOT NULL,
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    INDEX idx_activity_logs_created_at (created_at)
) ENGINE = InnoDB;

-- Phản ánh và yêu cầu chỉnh sửa thông tin từ cư dân gửi Ban quản trị.
CREATE TABLE IF NOT EXISTS feedbacks (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    apartment_id BIGINT       NOT NULL,
    username     VARCHAR(50)  NOT NULL,
    category     VARCHAR(30)  NOT NULL DEFAULT 'RESIDENT_INFO', -- RESIDENT_INFO / BILLING / VEHICLE / OTHER
    title        VARCHAR(150) NOT NULL,
    content      VARCHAR(1000) NOT NULL,
    status       VARCHAR(20)  NOT NULL DEFAULT 'PENDING',       -- PENDING / RESOLVED
    admin_reply  VARCHAR(500) NULL,
    resolved_by  VARCHAR(50)  NULL,
    resolved_at  DATETIME     NULL,
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_feedbacks_apartment FOREIGN KEY (apartment_id) REFERENCES apartments (id) ON DELETE CASCADE,
    INDEX idx_feedbacks_status (status),
    INDEX idx_feedbacks_apartment (apartment_id)
) ENGINE = InnoDB;

-- Thông báo trong ứng dụng gửi từ Ban quản trị tới từng tài khoản cư dân.
CREATE TABLE IF NOT EXISTS notifications (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    user_id    BIGINT       NOT NULL,
    title      VARCHAR(200) NOT NULL,
    message    VARCHAR(500) NOT NULL,
    is_read    BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    INDEX idx_notifications_user_read (user_id, is_read)
) ENGINE = InnoDB;
