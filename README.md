# Hệ thống Quản lý Chung cư BlueMoon

Ứng dụng Web quản lý căn hộ, nhân khẩu, phương tiện gửi xe, thu phí và thống kê báo cáo cho chung cư **BlueMoon** (Bài tập lớn môn Nhập môn Công nghệ phần mềm — Nhóm 3).

---

## 1. Công nghệ sử dụng

| Tầng | Công nghệ |
|---|---|
| **Backend** | Java 25, Spring Boot 4.2.0, Spring Data JPA, Spring Security, JJWT, Spring Mail (OTP), Apache POI (Excel `.xlsx`) |
| **Frontend** | React 19, Ant Design 6 (`antd`), React Router 7, Axios, Dayjs |
| **Database** | MySQL 8.0 (chạy qua Docker Compose) |

---

## 2. Cấu trúc thư mục

```text
bluemoon-apartment-management/
├── backend/                  # Spring Boot REST API (cổng 8080)
│   └── src/main/java/com/bluemoon/backend/
│       ├── config/           # SecurityConfig, JwtUtils, AdminSeeder, DataSeeder
│       ├── controller/       # AuthController, /admin/*, /user/*
│       ├── dto/              # Request / Response records (Bean Validation)
│       ├── entity/           # Apartment, Resident, Vehicle, FeeType, FeePeriod, Payment, User, ActivityLog
│       ├── enums/            # Role, ApartmentStatus, ResidentStatus, VehicleType, CalculationMethod, PaymentStatus
│       ├── exception/        # GlobalExceptionHandler & custom exceptions
│       ├── filter/           # JwtAuthFilter
│       ├── repository/       # Spring Data JPA repositories
│       ├── service/          # Nghiệp vụ hệ thống
│       ├── util/             # ExcelExportUtil (xuất báo cáo thu phí & nhân khẩu)
│       └── validation/       # Custom Bean Validators
├── frontend/                 # React SPA (cổng 3000)
│   └── src/
│       ├── api/              # axiosClient (JWT interceptor)
│       ├── components/       # ChangePasswordModal, ReceiptModal
│       ├── context/          # AuthContext
│       ├── pages/            # Dashboard, Apartments, Residents, Vehicles, Payments, Statistics, Users, ActivityLogs, MyPayments, Login, Register, ForgotPassword
│       └── utils/            # format.js (tiền tệ, ngày giờ)
├── docs/
│   └── HE_THONG_VA_LO_TRINH.md   # Bản đặc tả hệ thống, DB, API và lộ trình từng bước
├── docker-compose.yml        # Khởi chạy MySQL 8.0
├── init.sql                  # Script khởi tạo schema CSDL
└── .env.example              # Mẫu biến môi trường (copy sang .env)
```

---

## 3. Hướng dẫn cài đặt và chạy dự án

### Bước 1: Chuẩn bị môi trường
- **JDK 25**, **Maven 3.9+**
- **Node.js 18+ (LTS)** và **npm**
- **Docker Desktop** (hoặc MySQL 8.0 cài trực tiếp)

### Bước 2: Tạo file `.env`
Sao chép từ `.env.example`:
```powershell
Copy-Item .env.example .env
```
Mở `.env` và điền tối thiểu:
- `JWT_SECRET`: chuỗi ngẫu nhiên dài ít nhất 32 ký tự.
- Tài khoản Admin mặc định dùng để chấm bài / test nhanh: **`admin`** / **`Admin123456`** (email: `admin@bluemoon.vn`, có thể đổi trong `.env`).
- *(Tùy chọn)* `MAIL_USERNAME` và `MAIL_PASSWORD` (Gmail App Password 16 ký tự) để gửi OTP thật; nếu để trống, mã OTP sẽ in ra console log của Backend.

### Bước 3: Khởi động Database (MySQL 8.0)
```powershell
docker compose up -d
```

### Bước 4: Chạy Backend (http://localhost:8080)
```powershell
cd backend
mvn spring-boot:run
```

### Bước 5: Chạy Frontend (http://localhost:3000)
```powershell
cd frontend
npm install
npm start
```

---

## 4. Tài liệu chi tiết
Xem đầy đủ đặc tả hệ thống, thiết kế CSDL, danh mục API và lộ trình phát triển từng bước tại:
- [`docs/HE_THONG_VA_LO_TRINH.md`](docs/HE_THONG_VA_LO_TRINH.md)
