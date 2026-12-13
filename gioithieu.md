# Giới thiệu dự án: Phần mềm Quản lý Thu phí Chung cư BlueMoon

Bài tập lớn môn **Nhập môn Công nghệ phần mềm**, Nhóm 3.

> - Hướng dẫn cài đặt và chạy: [huongdan.md](huongdan.md)
> - Quy trình phát triển từng bước: [quytrinh.md](quytrinh.md)

---

## 1. Giới thiệu bài toán

Chung cư **BlueMoon** tọa lạc ngay ngã tư Văn Phú, khởi công năm 2021 và hoàn thành năm 2023. Tòa nhà xây trên diện tích 450 m², gồm 30 tầng: tầng 1 làm ki-ốt, 4 tầng đế, 24 tầng nhà ở và 1 tầng penthouse.

Hoạt động quản lý và thu phí do **Ban quản trị chung cư** (do cư dân bầu ra) thực hiện. Hàng tháng, Ban quản trị lập danh sách các khoản phí cần đóng với mỗi hộ gia đình và gửi thông báo thu tiền. Các khoản phí gồm:

| Khoản thu | Tính chất | Cách tính |
|---|---|---|
| **Phí dịch vụ chung cư** (vệ sinh, cảnh quan, thu gom rác, an ninh…) | Bắt buộc, theo tháng | Theo diện tích căn hộ, khoảng 2.500 – 16.500 đ/m²/tháng |
| **Phí quản lý chung cư** (quản lý, vận hành tòa nhà) | Bắt buộc, theo tháng | Theo diện tích, BlueMoon từ 7.000 đ/m² |
| **Các khoản đóng góp** (quỹ vì người nghèo, quỹ biển đảo, quỹ từ thiện…) | Tự nguyện, theo từng đợt | Hộ dân tự quyết số tiền |
| **Phí gửi xe** *(v2.0)* | Bắt buộc, theo tháng | Xe máy 70.000 đ/xe/tháng, ô tô 1.200.000 đ/xe/tháng |
| **Điện, nước, Internet** *(v2.0)* | Thu hộ, theo tháng | Theo thông báo của công ty cung cấp dịch vụ cho từng hộ |

**Vấn đề hiện tại:** Ban quản trị đang quản lý thu phí thủ công (sổ sách giấy, một phần dùng Excel), khó tra cứu, dễ sai sót và khó tổng hợp. Vì vậy cần xây dựng một **phần mềm quản lý thu phí** cho chung cư BlueMoon.

---

## 2. Mục tiêu của phần mềm

- **Tin học hóa việc thu phí:** tạo khoản thu, tự tính tiền cho từng hộ, ghi nhận thu tiền, theo dõi hộ còn nợ.
- **Quản lý thông tin cư trú:** căn hộ, hộ gia đình, nhân khẩu, tạm trú / tạm vắng, sẵn sàng cung cấp cho cơ quan chức năng khi được yêu cầu.
- **Tra cứu, tìm kiếm, thống kê** giúp Ban quản trị nắm được hiện trạng các khoản thu.
- **Bảo mật:** chỉ truy cập được sau khi đăng nhập, phân quyền theo vai trò.
- **Kết nối cư dân:** cư dân tự xem hóa đơn, thanh toán chuyển khoản, nhận thông báo và gửi phản ánh.

---

## 3. Đối tượng sử dụng

| Vai trò | Mô tả | Quyền chính |
|---|---|---|
| **Quản trị viên** (`ADMIN`) | Ban quản trị chung cư | Toàn quyền: căn hộ, nhân khẩu, xe, tài khoản, khoản thu, thu phí, thống kê, phản ánh, nhật ký |
| **Kế toán** (`ACCOUNTANT`) | Người phụ trách thu chi | Loại phí, đợt thu, hóa đơn, thu tiền / hoàn tiền, thống kê |
| **Cư dân** (`USER`) | Chủ hộ / người dân | Xem căn hộ, hóa đơn, xe của hộ mình; thanh toán VietQR; gửi phản ánh; nhận thông báo |

---

## 4. Phạm vi chức năng

### 4.1. Phiên bản v1.0 (theo đề bài)

| Yêu cầu của đề | Chức năng đã xây dựng |
|---|---|
| Quản lý thông tin các khoản thu phí, đóng góp | Quản lý **Loại phí** với 4 cách tính: theo m², cố định, theo từng hộ, tự nguyện; quản lý **Đợt thu** |
| Quản lý thu phí của các hộ gia đình | Tự sinh **hóa đơn** cho từng căn hộ theo đợt thu; ghi nhận thu tiền (nộp đủ / nộp thiếu), hoàn tiền, biên lai |
| Tra cứu, tìm kiếm | Tìm kiếm và lọc trên mọi danh sách (căn hộ, nhân khẩu, xe, hóa đơn, tài khoản…) |
| Thống kê cơ bản | Dashboard tổng quan; thống kê theo đợt / tháng / loại phí, tỷ lệ hoàn thành, danh sách hộ chưa nộp; biểu đồ |
| Quản lý căn hộ | Mã căn hộ, tầng, diện tích, chủ hộ, trạng thái (trống / có người ở) |
| Quản lý người dân, nhân khẩu | Nhân khẩu trong hộ, quan hệ với chủ hộ, CCCD (chặn trùng), **tạm trú / tạm vắng** kèm thời gian |
| Cung cấp thông tin cho cơ quan chức năng | **Xuất Excel** danh sách căn hộ, nhân khẩu, xe, báo cáo thu phí |
| Chỉ truy cập sau khi đăng nhập | Đăng nhập bằng **JWT**, phân quyền theo vai trò |
| Quản lý thông tin cá nhân, đổi mật khẩu | Trang Profile, ảnh đại diện, đổi email bằng OTP, đổi mật khẩu, quên mật khẩu |

### 4.2. Phiên bản v2.0 (theo đề bài)

| Yêu cầu của đề | Chức năng đã xây dựng |
|---|---|
| Phí gửi xe theo phương tiện đăng ký | Quản lý **xe gửi** của từng căn hộ (biển số, loại xe); phí gửi xe tự tính = số xe đang gửi × đơn giá (70.000 đ xe máy, 1.200.000 đ ô tô) |
| Thu hộ điện, nước, Internet | Loại phí **"Theo từng hộ"**: nhập số tiền riêng cho từng căn hộ theo thông báo của nhà cung cấp |

### 4.3. Chức năng mở rộng (ngoài đề bài)

- **Cổng Cư dân:** xem hóa đơn, lịch sử nộp tiền, biên lai; thanh toán bằng **mã VietQR** và tải ảnh chứng từ chuyển khoản lên để Ban quản trị đối chiếu.
- **Thông báo:** nhắc nợ (lưu chuông thông báo và gửi email) cho các hộ chưa đóng đủ; chuông thông báo cho Admin / Kế toán khi có thanh toán cần xác nhận, phản ánh mới, tài khoản chờ duyệt.
- **Phản ánh cư dân:** cư dân gửi phản ánh, Ban quản trị xử lý và trả lời.
- **Nhật ký thao tác (Audit Log):** ghi lại mọi thao tác quản trị quan trọng.
- **Xóa mềm & khôi phục:** đợt thu, hóa đơn, xe bị xóa vẫn khôi phục được; lịch sử nộp tiền không bao giờ bị xóa.
- **Bảo mật:** mật khẩu mã hóa BCrypt, chống dò mật khẩu (giới hạn số lần đăng nhập / gửi OTP), bí mật cấu hình trong `.env`.
- **Giao diện:** chế độ Sáng / Tối, nền động BlueMoon.

---

## 5. Luồng nghiệp vụ chính

Đề bài yêu cầu xử lý 4 luồng nghiệp vụ:

### Luồng 1: Đăng ký tài khoản
1. Cư dân nhập email, hệ thống gửi **mã OTP 6 số** qua Gmail.
2. Cư dân nhập mã OTP, thông tin cá nhân và căn hộ của mình để tạo tài khoản.
3. Tài khoản ở trạng thái **chờ duyệt**; Admin kiểm tra rồi kích hoạt.
4. Sau khi được duyệt, cư dân đăng nhập và nhận **JWT Token** để dùng hệ thống.

### Luồng 2: Tạo khoản thu
1. Admin / Kế toán tạo **Loại phí** (tên, đơn giá, cách tính, bắt buộc hay tự nguyện).
2. Tạo **Đợt thu** cho loại phí đó (VD: "Phí dịch vụ tháng 12/2026"), chọn đơn giá và thời gian thu.
3. Hệ thống tự sinh **hóa đơn** cho từng căn hộ đang có người ở:
   - Theo m²: Tiền = Diện tích × Đơn giá.
   - Cố định: Tiền = Đơn giá mỗi hộ; phí gửi xe: Tiền = Số xe đang gửi × Đơn giá.
   - Theo từng hộ (điện, nước, Internet): nhập số tiền riêng cho từng hộ.
   - Tự nguyện: không có số tiền phải nộp, hộ dân tự quyết.

### Luồng 3: Thu phí
1. Admin / Kế toán mở chi tiết đợt thu, chọn hóa đơn của một hộ.
2. Nhập **số tiền thực nộp**, ngày nộp, ghi chú; hệ thống ghi lại người thu.
3. Trạng thái hóa đơn tự cập nhật: **Chưa nộp** → **Nộp thiếu** → **Đã nộp**. Không cho thu vượt số còn thiếu; khoản tự nguyện nộp bao nhiêu cũng tính là đã nộp.
4. Nộp nhầm thì **hoàn tiền** (có lý do), hệ thống tính lại trạng thái.
5. Cư dân có thể chuyển khoản qua VietQR và gửi ảnh chứng từ; Admin / Kế toán đối chiếu rồi xác nhận thu tiền.

### Luồng 4: Thống kê các khoản đóng góp
1. Chọn bộ lọc: đợt thu, tháng, loại phí.
2. Hệ thống tính **tổng phải thu, tổng đã thu, tỷ lệ hoàn thành**, tách riêng các khoản tự nguyện, liệt kê **hộ chưa nộp**.
3. Hiển thị bằng biểu đồ tròn / cột và cho phép **xuất Excel** báo cáo.

---

## 6. Công nghệ sử dụng

Theo yêu cầu của đề: ứng dụng web dùng **Java (Spring Boot)** và **ReactJS**, kết nối cơ sở dữ liệu tập trung trên **MySQL**.

| Tầng | Công nghệ |
|---|---|
| **Backend** | Java 25, Spring Boot 4.2, Spring Data JPA, Spring Security + JWT, Spring Mail (OTP), Apache POI (Excel), MapStruct, Lombok |
| **Frontend** | React 19, Ant Design 6, React Router 7, Axios, ApexCharts, Dayjs |
| **Database** | MySQL 8.0 (chạy bằng Docker Compose), 11 bảng |

**Kiến trúc:** Client – Server tách biệt (RESTful API + Single Page Application). Backend phân lớp `Controller → Service → Repository → Entity`, trao đổi dữ liệu qua DTO.

---

## 7. Cơ sở dữ liệu

| Bảng | Nội dung |
|---|---|
| `apartments` | Căn hộ: mã căn, tầng, diện tích, chủ hộ, trạng thái |
| `residents` | Nhân khẩu: họ tên, CCCD, giới tính, ngày sinh, quan hệ với chủ hộ, tạm trú / tạm vắng |
| `vehicles` | Xe gửi: biển số, loại xe, căn hộ |
| `users` | Tài khoản: tên đăng nhập, mật khẩu (BCrypt), vai trò, căn hộ, trạng thái kích hoạt |
| `fee_types` | Loại phí: tên, đơn giá, cách tính, bắt buộc / tự nguyện |
| `fee_periods` | Đợt thu: tên đợt, loại phí, đơn giá, thời gian |
| `bills` | Hóa đơn của từng căn hộ trong từng đợt thu: số tiền phải nộp, đã nộp, trạng thái |
| `payments` | Lịch sử nộp tiền / hoàn tiền: số tiền, ngày nộp, người thu |
| `activity_logs` | Nhật ký thao tác quản trị |
| `feedbacks` | Phản ánh của cư dân |
| `notifications` | Thông báo gửi tới cư dân |
