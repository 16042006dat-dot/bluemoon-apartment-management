# Hướng dẫn cài đặt và chạy Hệ thống quản lý chung cư BlueMoon

Dự án gồm 3 phần, chạy theo thứ tự:

| Phần | Công nghệ | Lệnh chạy | Thư mục | Địa chỉ |
|---|---|---|---|---|
| Database | MySQL 8.0 (Docker) | `docker-compose up -d` | thư mục gốc | `localhost:3306` |
| Backend | Spring Boot 4.2 / Java 25 | `mvn spring-boot:run` | `backend/` | http://localhost:8080 |
| Frontend | React 19 | `npm start` | `frontend/` | http://localhost:3000 |

---

## 1. Cài đặt công cụ (chỉ làm 1 lần)

| Công cụ | Phiên bản | Kiểm tra bằng lệnh |
|---|---|---|
| [Docker Desktop](https://www.docker.com/products/docker-desktop/) | mới nhất | `docker --version` |
| [JDK](https://adoptium.net/) | **25 trở lên** | `java -version` |
| [Maven](https://maven.apache.org/download.cgi) | 3.9 trở lên | `mvn -v` |
| [Node.js](https://nodejs.org/) (kèm npm) | 18 trở lên | `node -v` và `npm -v` |
| [Git](https://git-scm.com/) | mới nhất | `git --version` |

> Sau khi cài JDK/Maven, nhớ thêm vào biến môi trường `PATH` (và đặt `JAVA_HOME`), rồi **mở lại terminal** để lệnh có hiệu lực.

---

## 2. Lấy code và cấu hình (chỉ làm 1 lần)

### 2.1. Clone dự án

```powershell
git clone https://github.com/16042006dat-dot/bluemoon-apartment-management.git
cd bluemoon-apartment-management
```

### 2.2. Tạo file `.env` ở thư mục gốc

```powershell
Copy-Item .env.example .env
```

Mở file `.env` và điền tối thiểu các giá trị sau:

| Biến | Bắt buộc | Ghi chú |
|---|---|---|
| `JWT_SECRET` | **Có** | Chuỗi ngẫu nhiên ≥ 32 ký tự. Thiếu thì Backend không chạy được. Sinh bằng lệnh bên dưới. |
| `ADMIN_PASSWORD` | **Có** | Mật khẩu tài khoản `admin`, **ít nhất 8 ký tự**. Để trống hoặc ngắn hơn thì Backend **không** tạo tài khoản Admin. |
| `ADMIN_EMAIL` | Không | Email của Admin. |
| `SPRING_DATASOURCE_USERNAME` / `PASSWORD` | Không | Dùng Docker thì giữ nguyên `root` / `root`. |
| `MAIL_USERNAME` / `MAIL_PASSWORD` | Không | Gmail + App Password để gửi OTP. Để trống thì mã OTP chỉ in ra log Backend. |

Lệnh sinh `JWT_SECRET` (PowerShell):

```powershell
$b = New-Object byte[] 48; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b)
```

> File `.env` chứa mật khẩu nên đã bị `.gitignore` chặn. **Không** commit file này lên Git.

### 2.3. Cài thư viện cho Frontend

```powershell
cd frontend
npm install
cd ..
```

> Frontend không cần file `.env` riêng. Chỉ khi muốn đổi địa chỉ API hoặc cổng thì copy `frontend/.env.example` thành `frontend/.env`.

---

## 3. Chạy dự án (mỗi lần làm việc)

Mở **3 cửa sổ terminal** và chạy lần lượt:

### Bước 1: Bật Database (terminal 1, thư mục gốc)

Mở Docker Desktop trước, đợi Docker khởi động xong rồi chạy:

```powershell
docker-compose up -d
```

- Lệnh này tạo container MySQL `bluemoon_db`, chạy ngầm (`-d`), nên terminal được trả lại ngay.
- Kiểm tra container đã chạy: `docker ps` (thấy `bluemoon_db` có trạng thái `Up`).
- Lần đầu sẽ mất vài phút để tải image `mysql:8.0`.

### Bước 2: Chạy Backend (terminal 2)

```powershell
cd backend
mvn spring-boot:run
```

- Lần đầu Maven sẽ tải thư viện, mất vài phút.
- Chạy thành công khi log hiện dòng `Started BackendApplication ...` và Backend lắng nghe ở cổng `8080`.
- Khi khởi động, Backend tự tạo bảng (theo `schema.sql`), tài khoản Admin và dữ liệu mẫu (50 căn hộ, hộ gia đình, xe, loại phí, đợt thu, hóa đơn...).
- **Giữ nguyên terminal này**, tắt bằng `Ctrl + C`.

### Bước 3: Chạy Frontend (terminal 3)

```powershell
cd frontend
npm start
```

- Trình duyệt sẽ tự mở http://localhost:3000.
- **Giữ nguyên terminal này**, tắt bằng `Ctrl + C`.

### Đăng nhập

- **Admin:** tên đăng nhập `admin` (hoặc giá trị `ADMIN_USERNAME`), mật khẩu là `ADMIN_PASSWORD` trong `.env`.
- **Cư dân (chủ hộ mẫu):** tên đăng nhập và mật khẩu được ghi vào file `backend/tai-khoan-mau.csv` khi Backend chạy lần đầu.

---

## 4. Tắt dự án

1. Tắt Frontend và Backend: bấm `Ctrl + C` ở terminal 2 và 3.
2. Tắt Database (thư mục gốc):

```powershell
docker-compose down
```

Lệnh trên tắt và xóa container nhưng **giữ lại dữ liệu**. Lần sau `docker-compose up -d` dữ liệu vẫn còn.

### Xóa sạch Database để làm lại từ đầu

```powershell
docker-compose down -v
```

> ⚠️ Cờ `-v` xóa luôn volume `mysql_data`, tức là **mất toàn bộ dữ liệu** trong Database.
> Dùng khi: schema/dữ liệu mẫu vừa thay đổi sau khi pull code mới, hoặc Backend báo lỗi không khớp bảng.
> Sau đó chạy lại `docker-compose up -d` rồi `mvn spring-boot:run`, Backend sẽ tạo lại bảng và dữ liệu mẫu.
> Nhớ xóa file `backend/tai-khoan-mau.csv` cũ để file mới được ghi lại đúng mật khẩu.

---

## 5. Tóm tắt lệnh

```powershell
# Bật (theo thứ tự)
docker-compose up -d                  # thư mục gốc
cd backend; mvn spring-boot:run       # terminal 2
cd frontend; npm start                # terminal 3

# Tắt
docker-compose down                   # giữ dữ liệu
docker-compose down -v                # XÓA SẠCH dữ liệu
```

---

## 6. Lỗi thường gặp

| Lỗi | Nguyên nhân & cách sửa |
|---|---|
| `docker-compose` không nhận lệnh / `cannot connect to the Docker daemon` | Chưa mở Docker Desktop. Mở và đợi khởi động xong. Với Docker bản mới có thể dùng `docker compose up -d` (không có gạch nối). |
| `port 3306 is already allocated` / `Bind for 0.0.0.0:3306 failed` | Máy đang chạy MySQL khác ở cổng 3306. Tắt MySQL đó (Services → MySQL → Stop), hoặc đổi `DB_PORT=3307` trong `.env` và sửa `localhost:3306` thành `localhost:3307` trong `SPRING_DATASOURCE_URL`. |
| `Chưa cấu hình JWT_SECRET` | Chưa tạo `.env` hoặc `JWT_SECRET` trống / ngắn hơn 32 ký tự. Xem mục 2.2. |
| `Communications link failure` / `Connection refused` khi chạy Backend | Database chưa bật hoặc chưa khởi động xong. Chạy `docker ps` kiểm tra rồi đợi thêm vài giây và chạy lại. |
| `Access denied for user 'root'` | Mật khẩu trong `.env` khác với lúc tạo Database lần đầu. Chạy `docker-compose down -v` rồi `docker-compose up -d` lại. |
| `Schema-validation: missing column/table` | Database cũ không khớp code mới. Chạy `docker-compose down -v` rồi chạy lại. |
| `release version 25 not supported` / `invalid target release` | JDK quá cũ. Cài JDK 25 trở lên và kiểm tra `JAVA_HOME`. |
| `'mvn' is not recognized` | Chưa cài Maven hoặc chưa thêm vào `PATH`. |
| `Port 8080 was already in use` | Backend cũ vẫn đang chạy. Tắt terminal cũ hoặc đổi `SERVER_PORT` trong `.env` (khi đó tạo `frontend/.env` và sửa `REACT_APP_API_URL`). |
| Frontend báo lỗi CORS / không gọi được API | Kiểm tra Backend đang chạy và `CORS_ALLOWED_ORIGINS` trong `.env` có `http://localhost:3000`. |
| `'react-scripts' is not recognized` | Chưa chạy `npm install` trong thư mục `frontend`. |
| Không đăng nhập được Admin | `ADMIN_PASSWORD` trống hoặc ngắn hơn 8 ký tự nên Admin chưa được tạo (log Backend có dòng `AdminSeeder: ...`). Sửa `.env` rồi chạy lại Backend. Nếu Admin đã được tạo từ trước, đổi `ADMIN_PASSWORD` sẽ **không** đổi mật khẩu cũ; muốn làm lại thì `docker-compose down -v`. |
