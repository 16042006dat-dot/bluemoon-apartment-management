# ĐẶC TẢ HỆ THỐNG & LỘ TRÌNH PHÁT TRIỂN — BLUEMOON APARTMENT MANAGEMENT

Tài liệu này tổng hợp đầy đủ kiến trúc, cơ sở dữ liệu, danh mục chức năng, API và lộ trình triển khai từng bước cho hệ thống **Quản lý Chung cư BlueMoon** (Nhóm 3 — Nhập môn Công nghệ phần mềm).

---

## PHẦN 1. KIẾN TRÚC & NGUYÊN TẮC TỔ CHỨC MÃ NGUỒN

### 1.1. Kiến trúc tổng thể
- **Mô hình:** Client–Server tách biệt hoàn toàn (RESTful API + Single Page Application).
- **Backend (`Spring Boot 4.2` / `Java 25`):**
  - Phân lớp chuẩn: `Controller` → `Service` → `Repository` → `Entity` (MySQL 8.0).
  - Xác thực **Stateless JWT** (`JwtAuthFilter` + `SecurityConfig`), mã hóa mật khẩu bằng **BCrypt**.
  - Kiểm tra dữ liệu đầu vào ở tầng `Controller` (`@Valid` + Custom Validators), xử lý lỗi tập trung qua `GlobalExceptionHandler`.
- **Frontend (`React 19` + `Ant Design 6`):**
  - Giao diện quản trị có thanh điều hướng theo vai trò (`ADMIN` / `USER`), bảo vệ route qua `ProtectedRoute`.
  - Giao tiếp API tập trung qua `axiosClient` (tự động gắn `Bearer Token` và chuẩn hóa thông báo lỗi).

### 1.2. Chuẩn mã nguồn sạch (Clean Code Conventions)
1. **Tiền tệ:** Luôn dùng `DECIMAL(15,2)` trong MySQL và `BigDecimal` trong Java (tuyệt đối không dùng `double`/`float`).
2. **DTO:** Dùng Java `record` bất biến kết hợp Bean Validation (`@NotBlank`, `@Size`, `@StrongPassword`...).
3. **Phân tách trách nhiệm:** Controller không chứa logic nghiệp vụ; mọi thao tác ghi DB nằm trong `@Transactional` ở tầng Service.
4. **Truy vết:** Các thao tác quản trị quan trọng được ghi vào bảng `activity_logs` (Audit Log).

---

## PHẦN 2. THIẾT KẾ CƠ SỞ DỮ LIỆU (8 BẢNG)

| STT | Tên bảng | Mô tả | Quan hệ chính |
|---:|---|---|---|
| 1 | `apartments` | Thông tin căn hộ (mã căn hộ, tầng, diện tích, chủ hộ, số nhân khẩu, trạng thái `EMPTY`/`OCCUPIED`) | 1–N với `residents`, `vehicles`, `payments`, `users` |
| 2 | `residents` | Nhân khẩu trong hộ (họ tên, giới tính, ngày sinh, CCCD, quan hệ với chủ hộ, tình trạng `RESIDENT`/`TEMP_AWAY`/`TEMP_RESIDENT`, thời gian & ghi chú tạm trú/tạm vắng) | N–1 với `apartments` (`ON DELETE CASCADE`) |
| 3 | `vehicles` | Phương tiện gửi xe của căn hộ (biển số duy nhất, loại `MOTORBIKE`/`CAR`, hãng xe, trạng thái `active`) | N–1 với `apartments` |
| 4 | `fee_types` | Danh mục khoản thu (tên, đơn giá, cách tính `PER_M2`/`FIXED`/`VOLUNTARY`/`PER_VEHICLE`, bắt buộc/tự nguyện) | 1–N với `payments` |
| 5 | `fee_periods` | Đợt thu phí (tên đợt, `start_date`, `end_date`, mô tả) | 1–N với `payments` |
| 6 | `payments` | Phiếu thu phí theo từng căn hộ – loại phí – đợt thu (`amount_due`, `amount_paid`, `status`, `payment_date`, `collected_by`, `note`) | N–1 với `apartments`, `fee_types`, `fee_periods`; `UNIQUE(apartment_id, fee_type_id, fee_period_id)` |
| 7 | `users` | Tài khoản đăng nhập (`username`, `password` BCrypt, `full_name`, `email`, `role` `ADMIN`/`USER`, `apartment_id`, `enabled`) | N–1 với `apartments` (`ON DELETE SET NULL`) |
| 8 | `activity_logs` | Nhật ký thao tác hệ thống / Audit Log (`username`, `action`, `target_type`, `description`, `created_at`) | Độc lập phục vụ kiểm toán (`NFR-005`) |

---

## PHẦN 3. DANH MỤC CHỨC NĂNG & API THEO PHÂN HỆ

### 3.1. Phân hệ Xác thực & Tài khoản (`EP-05`)
- `POST /api/auth/login` — Đăng nhập, trả JWT Token và thông tin người dùng (`US11`).
- `POST /api/auth/register/send-otp` — Gửi mã OTP 6 chữ số tới email đăng ký.
- `POST /api/auth/register` — Cư dân tự đăng ký tài khoản (trạng thái chờ Admin duyệt).
- `GET /api/auth/me` — Lấy thông tin tài khoản đang đăng nhập.
- `PUT /api/auth/change-password` — Đổi mật khẩu tài khoản hiện tại (`US12`).
- `POST /api/auth/forgot-password/send-otp` — Gửi mã OTP đặt lại mật khẩu.
- `POST /api/auth/forgot-password/reset` — Xác thực OTP và đặt lại mật khẩu mới.

### 3.2. Phân hệ Quản lý Căn hộ & Nhân khẩu (`EP-01`)
- `GET/POST/PUT/DELETE /api/admin/apartments` — Quản lý danh sách căn hộ (`US01`).
- `GET/POST/PUT/DELETE /api/admin/residents` — Quản lý nhân khẩu, chủ hộ, đăng ký tạm trú / tạm vắng kèm ngày bắt đầu & kết thúc (`US02`, `US03`).
- `GET /api/admin/residents/export` — Xuất báo cáo Excel danh sách nhân khẩu / tạm trú / tạm vắng (`US04`).

### 3.3. Phân hệ Quản lý Phương tiện gửi xe (`EP-06` — v2.0)
- `GET/POST/PUT/DELETE /api/admin/vehicles` — Quản lý xe máy (70.000đ/tháng) và ô tô (1.200.000đ/tháng).
- `GET /api/admin/vehicles/fee` — Tính tổng phí gửi xe theo căn hộ.

### 3.4. Phân hệ Quản lý Khoản thu, Đợt thu & Phiếu thu (`EP-02`, `EP-03`)
- `GET/POST /api/admin/fee-types` — Quản lý danh mục khoản thu (`US05`).
- `GET/POST /api/admin/fee-periods` — Quản lý đợt thu phí.
- `GET /api/admin/payments` — Tra cứu phiếu thu (lọc theo đợt thu, trạng thái, hộ nợ quá hạn `US08`).
- `POST /api/admin/payments/generate-all` — Tự tính và sinh phiếu thu hàng loạt (`US06`).
- `PUT /api/admin/payments/{id}/pay` — Xác nhận thu tiền + hỗ trợ **In biên lai điện tử** trên giao diện (`US07`).

### 3.5. Phân hệ Dashboard, Thống kê & Nhật ký (`EP-04`, `NFR-005`)
- `GET /api/admin/statistics/summary` — Thống kê tổng hợp thu phí (`US10`).
- `GET /api/admin/statistics/dashboard` — Tổng quan KPI (căn hộ, nhân khẩu thường trú/tạm trú/tạm vắng, phương tiện, công nợ, tỷ lệ thu phí).
- `GET /api/admin/statistics/export` — Xuất báo cáo thu phí ra file Excel `.xlsx`.
- `GET /api/admin/activity-logs` — Xem nhật ký thao tác hệ thống (`NFR-005`).

### 3.6. Phân hệ Quản lý Tài khoản (Admin) & Cổng Cư dân (`USER`)
- `GET/POST /api/admin/users`, `PUT /api/admin/users/{id}/enabled` — Admin duyệt/khóa/mở khóa tài khoản.
- `GET /api/user/my-apartment`, `/my-payments`, `/my-vehicles` — Cư dân tra cứu căn hộ, phiếu thu (kèm in biên lai) và xe gửi (`US09`).

---

## PHẦN 4. LỘ TRÌNH THỰC HIỆN CHI TIẾT (NHÁNH `td`)

### Giai đoạn nền tảng (Đã có sẵn từ `main`)
- [x] **Bước 0.1:** Khởi tạo cấu trúc Spring Boot + React + MySQL Docker (`init.sql`, `docker-compose.yml`).
- [x] **Bước 0.2:** Xác thực JWT, đăng ký cư dân bằng OTP, AdminSeeder & DataSeeder 50 căn hộ mẫu.
- [x] **Bước 0.3:** CRUD Căn hộ, Phương tiện gửi xe, Loại phí, Đợt thu, Tạo phiếu thu hàng loạt & Xác nhận thu tiền.
- [x] **Bước 0.4:** Thống kê thu phí, Xuất Excel thu phí, Quản lý Tài khoản và Trang Cư dân (`MyPayments`).

### Giai đoạn hoàn thiện v1.0 & Nâng cấp hệ thống (Thực hiện lần lượt trên nhánh `td`)
- [x] **Bước 1 — Đổi mật khẩu & Quên mật khẩu bằng OTP (`US12`):**
  - **1.1 (Backend):** Tạo `ChangePasswordRequest`, `ResetPasswordRequest`; mở rộng `UserRepository` (`findByEmail`), `AuthService`, `AuthController` và `SecurityConfig`.
  - **1.2 (Frontend):** Tạo `ChangePasswordModal.jsx` gắn trên thanh Header cho cả Admin & Cư dân; tạo trang `ForgotPassword.jsx` (`/forgot-password`) và nối link từ `Login.jsx`.
- [x] **Bước 2 — Quản lý Nhân khẩu, Tạm trú/Tạm vắng & Xuất báo cáo (`US02`, `US03`, `US04`):**
  - **2.1 (Backend):** Bổ sung `gender`, `tempStartDate`, `tempEndDate`, `tempNote` vào `Resident`, `init.sql`, `ResidentRequest`, `ResidentService`; thêm hàm xuất Excel nhân khẩu trong `ExcelExportUtil` và endpoint `GET /api/admin/residents/export`.
  - **2.2 (Frontend):** Tạo trang `Residents.jsx` (`/residents`) đầy đủ CRUD nhân khẩu, lọc theo căn hộ & tình trạng cư trú, khai báo tạm trú/tạm vắng (có ngày bắt đầu–kết thúc), xuất Excel báo cáo nhân khẩu.
- [x] **Bước 3 — In biên lai thu phí & Cảnh báo hộ nợ quá hạn (`US07`, `US08`):**
  - **3.1 (Frontend):** Tạo component `ReceiptModal.jsx` hiển thị mẫu biên lai thu phí chuẩn (mã phiếu, căn hộ, chủ hộ, khoản thu, đợt thu, số tiền, ngày nộp, người thu) và hỗ trợ in trực tiếp.
  - **3.2 (Frontend):** Tích hợp nút **In biên lai** vào `Payments.jsx` & `MyPayments.jsx`; bổ sung nhận diện & bộ lọc **Quá hạn** (dựa theo `feePeriod.endDate < hôm nay` với phiếu `UNPAID`) kèm thanh cảnh báo trên `Payments.jsx`.
- [x] **Bước 4 — Dashboard tổng quan & Nhật ký thao tác (`ActivityLog` — `NFR-005`):**
  - **4.1 (Backend):** Tạo bảng `activity_logs` (`init.sql`), entity `ActivityLog`, `ActivityLogRepository`, `ActivityLogService`, `ActivityLogController` (`/api/admin/activity-logs`); tích hợp ghi log vào các nghiệp vụ chính (`ResidentService`, `PaymentService`, `AuthService`); thêm API `GET /api/admin/statistics/dashboard`.
  - **4.2 (Frontend):** Tạo trang `Dashboard.jsx` (`/dashboard` làm trang chủ mới của Admin) và trang `ActivityLogs.jsx` (`/activity-logs`); cập nhật menu điều hướng trong `App.js` và `Login.jsx`.
- [x] **Bước 5 — Rà soát toàn diện mã nguồn & Kiểm tra `git status`:**
  - Đối chiếu toàn bộ import, kiểu dữ liệu, route, API contract giữa Backend và Frontend; cập nhật trạng thái hoàn thành trong tài liệu này.
