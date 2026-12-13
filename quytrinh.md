# Hệ thống Quản lý Chung cư BlueMoon

Ứng dụng Web quản lý căn hộ, nhân khẩu, phương tiện gửi xe, thu phí và thống kê báo cáo cho chung cư **BlueMoon** (Bài tập lớn môn Nhập môn Công nghệ phần mềm — Nhóm 3).

> Hướng dẫn cài đặt và chạy dự án: xem [huongdan.md](huongdan.md).

---

## 1. Công nghệ sử dụng

| Tầng | Công nghệ |
|---|---|
| **Backend** | Java 25, Spring Boot 4.2.0, Spring Data JPA, Spring Security, JJWT, Spring Mail (OTP), Apache POI (Excel `.xlsx`), MapStruct, Lombok |
| **Frontend** | React 19, Ant Design 6 (`antd`), React Router 7, Axios, Dayjs, ApexCharts |
| **Database** | MySQL 8.0 (chạy qua Docker Compose) |

---

## 2. Cấu trúc thư mục

```text
bluemoon-apartment-management/
├── backend/                  # Spring Boot REST API (cổng 8080)
│   └── src/main/
│       ├── java/com/bluemoon/backend/
│       │   ├── config/       # SecurityConfig, JwtUtils, AdminSeeder, DataSeeder, FeeDataSeeder...
│       │   ├── controller/   # AuthController, /admin/*, /user/*
│       │   ├── dto/          # Request / Response records (Bean Validation)
│       │   ├── entity/       # Apartment, Resident, Vehicle, FeeType, FeePeriod, Bill, Payment,
│       │   │                 # User, ActivityLog, Feedback, Notification
│       │   ├── enums/        # Role, ApartmentStatus, ResidentStatus, VehicleType,
│       │   │                 # CalculationMethod, BillStatus, FeePeriodStatus
│       │   ├── exception/    # GlobalExceptionHandler & custom exceptions
│       │   ├── filter/       # JwtAuthFilter, RateLimitFilter
│       │   ├── mapper/       # MapStruct (Entity <-> DTO)
│       │   ├── repository/   # Spring Data JPA repositories
│       │   ├── service/      # Nghiệp vụ hệ thống
│       │   ├── util/         # ExcelExportUtil (xuất báo cáo thu phí, căn hộ, nhân khẩu, xe)
│       │   └── validation/   # Custom Bean Validators
│       └── resources/
│           ├── application.properties
│           └── schema.sql    # Script khởi tạo schema CSDL (11 bảng)
├── frontend/                 # React SPA (cổng 3000)
│   └── src/
│       ├── api/              # axiosClient (JWT interceptor)
│       ├── components/       # ProfileModal, VietQrModal, ReceiptModal, ChangePasswordModal, ErrorBoundary...
│       ├── context/          # AuthContext, ThemeContext (Sáng / Tối)
│       ├── pages/            # Dashboard, Apartments, Residents, Vehicles, FeeTypes, FeePeriods,
│       │                     # FeePeriodDetail, Statistics, Users, Feedbacks, ActivityLogs,
│       │                     # MyPayments, Login, Register, ForgotPassword
│       ├── styles/           # theme.css
│       └── utils/            # format.js (tiền tệ, ngày giờ), constants.js, form.js
├── image/                    # Ảnh tải lên: avatars/, payment-proofs/
├── docs/
│   └── HE_THONG_VA_LO_TRINH.md   # Bản đặc tả hệ thống, DB, API và lộ trình từng bước
├── docker-compose.yml        # Khởi chạy MySQL 8.0
└── .env.example              # Mẫu biến môi trường (copy sang .env)
```

---

## 3. Quy trình phát triển từng bước

### GIAI ĐOẠN 1: KHỞI TẠO NỀN MÓNG (Database & Entity)
*Mục tiêu: Có dữ liệu dưới DB và ánh xạ được lên Java.*

*   **Bước 1.1: Thêm `init.sql`**
    *   Tạo các bảng cơ bản `apartments`, `fee_types`, `fee_periods`, `payments`. Dùng `DECIMAL` cho tiền.
*   **Bước 1.2: Tạo các Entity**
    *   `Apartment`, `FeeType`, `FeePeriod`, `Payment` ánh xạ với các bảng trên.
*   **Bước 1.3: Tạo các Repository**
    *   `ApartmentRepository`, `FeeTypeRepository`, `FeePeriodRepository`, `PaymentRepository` (`extends JpaRepository`).

### GIAI ĐOẠN 2: XÂY DỰNG API CỐT LÕI
*Mục tiêu: Chạy được luồng Tạo khoản thu → Thu tiền → Thống kê (chưa cần đăng nhập).*

*   **Bước 2.1: Thêm `SecurityConfig`**
    *   Tạm thời mở khóa toàn bộ API (`permitAll`) để dễ test.
*   **Bước 2.2: Viết `ApartmentController`**
    *   Thêm, sửa, xóa, xem căn hộ.
*   **Bước 2.3: Viết `PaymentController`**
    *   API tạo phiếu thu hàng loạt cho tất cả căn hộ (Tiền = Diện tích × Đơn giá).
    *   API xác nhận thu tiền: cập nhật trạng thái `PAID`, lưu số tiền thực nộp.
*   **Bước 2.4: Viết `StatisticsController`**
    *   Thống kê tổng tiền đã thu, số hộ chưa đóng.

### GIAI ĐOẠN 3: XÂY DỰNG GIAO DIỆN CƠ BẢN (ReactJS)
*Mục tiêu: Hiển thị dữ liệu lên web, thao tác được bằng chuột.*

*   **Bước 3.1: Khởi tạo dự án React**
    *   `npx create-react-app frontend`.
*   **Bước 3.2: Viết `axiosClient.js` kết nối tới Backend (port 8080)**
    *   Cấu hình địa chỉ API dùng chung cho toàn bộ Frontend.
*   **Bước 3.3: Viết giao diện 3 trang**
    *   Quản lý căn hộ (`Apartments`), Quản lý thu phí (`Payments`), Thống kê (`Statistics`).
*   **Bước 3.4: Cấu hình `App.js`**
    *   Chuyển đổi qua lại giữa các trang.

### GIAI ĐOẠN 4: NÂNG CẤP KIẾN TRÚC (Refactoring)
*Mục tiêu: Code gọn gàng, đúng mô hình phân lớp Controller → Service → Repository.*

*   **Bước 4.1: Tách logic từ Controller sang package `service`**
    *   `ApartmentService`, `FeeService`, `PaymentService`, `StatisticsService`. Controller chỉ còn gọi Service.
*   **Bước 4.2: Thêm package `enums`**
    *   `ApartmentStatus`, `PaymentStatus`, `CalculationMethod` thay cho chuỗi trạng thái, tránh gõ sai.
*   **Bước 4.3: Thêm `DataSeeder`**
    *   Tự động tạo 30 tầng, 150 căn hộ mỗi khi ứng dụng khởi động.

### GIAI ĐOẠN 5: BẢO MẬT & ĐĂNG NHẬP (Security & Login)
*Mục tiêu: Phân quyền Admin / User, bảo vệ API.*

*   **Bước 5.1: Thêm bảng `users`, Entity `User`, enum `Role` và `UserRepository`**
*   **Bước 5.2: Thêm thư viện JJWT và `JwtUtils`**
    *   Hàm tạo và giải mã Token; khóa bí mật đọc từ file `.env`.
*   **Bước 5.3: Viết `JwtAuthFilter` kiểm tra Token trên mọi request**
*   **Bước 5.4: Viết `AuthController` xử lý `/api/auth/login` và trả về Token**
*   **Bước 5.5: Bật phân quyền trong `SecurityConfig`**
    *   Chặn `/api/admin/**` nếu không có quyền ADMIN; tách Controller thành 2 nhóm Admin / User.
*   **Bước 5.6: Trang Login, `AuthContext`**
    *   Lưu Token vào `localStorage`, Axios tự đính kèm `Authorization: Bearer <token>` vào Header.

### GIAI ĐOẠN 6: TÍNH NĂNG NÂNG CAO & MỞ RỘNG HỆ THỐNG
*Mục tiêu: Hoàn thiện các yêu cầu phụ của đề, nâng cấp cấu trúc và bảo mật.*

*   **Bước 6.1: Đăng ký tài khoản cư dân xác thực bằng OTP qua Gmail**
    *   Cấu hình Spring Mail, `OtpService` gửi mã OTP; trang `Register.jsx`.
*   **Bước 6.2: Xuất báo cáo thu phí ra file Excel**
    *   Dùng Apache POI (`ExcelExportUtil`).
*   **Bước 6.3 (v2.0): Thêm bảng `vehicles` và tính phí gửi xe**
    *   Xe máy 70.000đ / tháng, ô tô 1.200.000đ / tháng.
*   **Bước 6.4: Validation nâng cao với các annotation tự viết**
    *   `@ApartmentCode`, `@UniqueApartmentCode`, `@UniqueEmail`, `@StrongPassword`, `@PhoneNumber`, `@LicensePlate`.
*   **Bước 6.5: Nâng cấp cấu trúc: DTO + MapStruct**
    *   Bộ DTO dạng `record` + Bean Validation, MapStruct chuyển Entity ↔ DTO.
    *   Viết `schema.sql` thủ công, Hibernate chỉ `validate`.
    *   Tách Loại phí → Đợt thu → Hóa đơn (`bills`) → Lịch sử nộp tiền (`payments`); hóa đơn phí gửi xe; đổi / xem mật khẩu.
    *   Frontend: trang Loại phí, Đợt thu, Chi tiết đợt thu, Thống kê bằng ApexCharts (lọc theo tháng và loại phí).
*   **Bước 6.6: Kích hoạt xóa mềm**
    *   Xóa mềm đợt thu, hóa đơn, xe (`deleted_at`, `deleted_by`); lịch sử nộp tiền không bao giờ bị xóa.
    *   Truy vấn, thống kê, Excel chỉ lấy dữ liệu đang dùng.
    *   Hóa đơn đã nộp tiền phải hoàn tiền (ghi 1 dòng số âm kèm lý do) rồi mới xóa được.
    *   Mục "Đã xóa" và nút Khôi phục ở trang Đợt thu, Hóa đơn, Xe gửi.
*   **Bước 6.7: Cập nhật DB, bổ sung ActivityLog, Feedback, Notification**
    *   Cập nhật `schema.sql`: bảng `activity_logs`, `feedbacks`, `notifications`, cột mới cho `residents`; bộ tự tương thích DB cũ.
    *   Nhật ký thao tác (Audit Log), Phản ánh cư dân, Thông báo; API cập nhật Profile.
*   **Bước 6.8: Bổ sung quản lý Nhân khẩu**
    *   Bảng `residents`: nhân khẩu, chủ hộ, quan hệ với chủ hộ; tạm trú / tạm vắng kèm thời gian; chặn trùng CCCD.
    *   Thu hộ Điện / Nước / Internet, thống kê Dashboard, xuất Excel nhân khẩu.
*   **Bước 6.9: Tăng cường bảo mật**
    *   `RateLimitFilter` chống brute-force đăng nhập / OTP, OWASP Security Headers, ẩn stacktrace.
    *   Siết `.gitignore`, tài khoản Admin và mọi bí mật lấy từ `.env`.

### GIAI ĐOẠN 7: HOÀN THIỆN GIAO DIỆN & CỔNG CƯ DÂN
*Mục tiêu: Đủ màn hình cho Admin và Cư dân, giao diện đồng bộ, không còn lỗi vặt.*

*   **Bước 7.1: Việt hóa**
    *   Đổi cách tính `UTILITY` thành "Theo từng hộ", bỏ chữ "(thu hộ)" trong tên loại phí.
*   **Bước 7.2: Bổ sung các trang quản lý**
    *   Trang Dashboard, Nhân khẩu, Phản ánh, Nhật ký; Modal Profile; chuông thông báo tự động.
    *   Cổng Cư dân: VietQR, Lịch sử, Biên lai, Phản ánh; Sidebar riêng cho Cư dân.
    *   Ảnh đại diện, đổi email bằng OTP, sửa CCCD và giới tính (đồng bộ 2 chiều).
*   **Bước 7.3: Hệ thống giao diện và chức năng thanh toán**
    *   Giao diện BlueMoon: `theme.css`, chế độ Sáng / Tối, logo / favicon, nền động Chiều tà → Đêm trăng, Mặt Trăng 3D.
    *   Chứng từ chuyển khoản: cư dân tải ảnh CK, Admin xem đối chiếu và cập nhật ảnh VietQR.
    *   Lưu ảnh trong thư mục `image/`, thêm `ErrorBoundary`.
*   **Bước 7.4: Lỗi `validateFields`**
    *   Bắt gọn lỗi `validateFields` trên toàn bộ Modal (Thu tiền, Hoàn tiền, Căn hộ, Nhân khẩu, Profile…), không còn màn hình lỗi đỏ.
    *   Bỏ qua căn trống khi tạo hóa đơn / nhắc nợ, thêm nút Hoàn tiền trực tiếp, chặn thu vượt số còn thiếu.
*   **Bước 7.5: Thông báo hóa đơn**
    *   Chuông của Admin / Kế toán báo **"Cần xác nhận thanh toán"** khi cư dân đã gửi ảnh chuyển khoản mà hóa đơn chưa được xác nhận; bấm vào mở thẳng chi tiết đợt thu.
    *   Chuông tự làm mới, hiển thị thời gian của từng thông báo.
