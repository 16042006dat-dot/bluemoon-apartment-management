package com.bluemoon.backend.config;

import com.bluemoon.backend.entity.*;
import com.bluemoon.backend.enums.BillStatus;
import com.bluemoon.backend.enums.ResidentStatus;
import com.bluemoon.backend.enums.Role;
import com.bluemoon.backend.repository.*;
import com.bluemoon.backend.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Bổ sung dữ liệu mẫu cho các cột / bảng mới, chạy sau DataSeeder và FeeDataSeeder:
 * giới tính, thông tin tạm trú / tạm vắng của nhân khẩu; CCCD, giới tính, ảnh đại diện của tài khoản cư dân;
 * ảnh chuyển khoản của hóa đơn; phản ánh, thông báo và nhật ký thao tác.
 * Dùng được cho cả DB cũ: chỉ điền chỗ còn trống, không sửa dữ liệu đã có, chạy lại nhiều lần không bị trùng.
 * Ảnh do chương trình tự vẽ (ghi rõ "ảnh mẫu"), lưu trong thư mục image/ giống ảnh người dùng tải lên.
 */
@Slf4j
@Component
@Order(5)
@RequiredArgsConstructor
@ConditionalOnProperty(name = "bluemoon.seed.enabled", havingValue = "true", matchIfMissing = true)
public class ExtraDataSeeder implements CommandLineRunner {

    static final String MALE = "Nam";
    static final String FEMALE = "Nữ";

    private static final Set<String> MALE_MIDDLE = Set.of("Văn", "Đức", "Minh", "Quốc", "Hữu", "Thành", "Gia", "Công", "Đình", "Trọng");
    private static final Set<String> FEMALE_MIDDLE = Set.of("Thị", "Thu", "Ngọc", "Thanh", "Mai", "Kim", "Bảo", "Thùy", "Diệu", "Phương");

    private static final String[] TENANT_NOTES = {
            "Thuê nhà, quê Nam Định", "Sinh viên thuê ở ghép, quê Thanh Hóa", "Người lao động thuê nhà, quê Nghệ An",
            "Thuê nhà theo hợp đồng 1 năm, quê Hải Dương", "Ở cùng người thân, quê Thái Bình"
    };
    private static final String[] AWAY_NOTES = {
            "Đi công tác tại TP. Hồ Chí Minh", "Du học tại Nhật Bản", "Đi làm tại Bình Dương",
            "Về quê chăm sóc bố mẹ", "Đi lao động tại Hàn Quốc"
    };
    private static final Color[] AVATAR_COLORS = {
            new Color(0x1677FF), new Color(0x13A8A8), new Color(0x722ED1), new Color(0xEB2F96),
            new Color(0xFA8C16), new Color(0x52C41A), new Color(0x2F54EB)
    };

    /** Mẫu phản ánh: {loại, tiêu đề, nội dung, trả lời của BQL (null = chưa xử lý)}. */
    private static final String[][] FEEDBACKS = {
            {"RESIDENT_INFO", "Cập nhật CCCD cho con", "Con tôi vừa được cấp CCCD mới, nhờ Ban quản trị cập nhật lại thông tin nhân khẩu giúp gia đình.",
                    "Ban quản trị đã cập nhật số CCCD mới. Gia đình kiểm tra lại ở mục Nhân khẩu giúp nhé."},
            {"BILLING", "Đã chuyển khoản nhưng vẫn báo chưa nộp", "Tôi đã chuyển khoản phí dịch vụ tháng trước nhưng trên hệ thống vẫn hiện chưa đóng, mong BQL kiểm tra.",
                    "Kế toán đã đối chiếu sao kê và xác nhận khoản tiền của căn hộ. Xin lỗi gia đình vì sự chậm trễ."},
            {"VEHICLE", "Đăng ký thêm xe máy", "Gia đình mới mua thêm 1 xe máy Honda Vision, xin đăng ký gửi xe từ tháng này.", null},
            {"OTHER", "Đèn hành lang bị hỏng", "Đèn hành lang gần thang máy tầng tôi bị hỏng mấy hôm nay, buổi tối đi lại rất tối.",
                    "Bộ phận kỹ thuật đã thay bóng đèn mới. Cảm ơn gia đình đã phản ánh."},
            {"BILLING", "Xin gia hạn nộp phí quản lý", "Tháng này gia đình có việc đột xuất, xin được nộp phí quản lý chậm khoảng 1 tuần.", null},
            {"RESIDENT_INFO", "Báo tạm vắng", "Con trai tôi đi học xa từ tháng sau, nhờ BQL ghi nhận tạm vắng giúp gia đình.",
                    "Ban quản trị đã ghi nhận tạm vắng cho nhân khẩu này."},
            {"OTHER", "Tiếng ồn sau 22 giờ", "Căn hộ tầng trên thường xuyên gây ồn sau 22 giờ, mong BQL nhắc nhở giúp.", null},
            {"VEHICLE", "Xe đã bán, xin ngừng gửi", "Gia đình đã bán xe ô tô, xin ngừng gửi xe và không tính phí gửi ô tô từ tháng sau.",
                    "Ban quản trị đã chuyển xe sang trạng thái ngừng gửi."},
            {"OTHER", "Thang máy kêu to", "Thang máy số 2 mấy hôm nay chạy có tiếng kêu lạ, mong BQL cho kiểm tra.", null},
            {"BILLING", "Hỏi về tiền nước tháng này", "Tiền nước tháng này của gia đình cao hơn bình thường, nhờ BQL kiểm tra lại chỉ số đồng hồ.", null}
    };

    private final ResidentRepository residentRepository;
    private final UserRepository userRepository;
    private final BillRepository billRepository;
    private final PaymentRepository paymentRepository;
    private final FeedbackRepository feedbackRepository;
    private final NotificationRepository notificationRepository;
    private final ActivityLogRepository activityLogRepository;
    private final FileStorageService fileStorageService;

    @Override
    @Transactional
    public void run(String... args) {
        int residents = fillResidents();
        int users = fillUsers();
        int proofs = fillPaymentProofs();
        int feedbacks = feedbackRepository.count() == 0 ? seedFeedbacks() : 0;
        int notifications = notificationRepository.count() == 0 ? seedNotifications() : 0;
        int logs = activityLogRepository.existsByUsernameNot("system") ? 0 : seedActivityLogs();
        log.info("ExtraDataSeeder: bổ sung {} nhân khẩu, {} tài khoản, {} ảnh chuyển khoản; tạo {} phản ánh, {} thông báo, {} dòng nhật ký",
                residents, users, proofs, feedbacks, notifications, logs);
    }

    // ------------------------------ Nhân khẩu ------------------------------

    /** Giới tính đoán theo tên đệm; tạm trú / tạm vắng thì thêm ngày bắt đầu, kết thúc và lý do. */
    private int fillResidents() {
        LocalDate today = LocalDate.now();
        int changed = 0;
        for (Resident r : residentRepository.findAll()) {
            boolean touched = false;
            if (r.getGender() == null) {
                String gender = genderOf(r.getFullName());
                if (gender != null) {
                    r.setGender(gender);
                    touched = true;
                }
            }
            if (r.getStatus() != ResidentStatus.RESIDENT && r.getTempStartDate() == null) {
                Random rnd = random(r.getApartment().getApartmentCode() + "/" + r.getFullName());
                boolean away = r.getStatus() == ResidentStatus.TEMP_AWAY;
                LocalDate start = today.minusMonths(1 + rnd.nextInt(away ? 6 : 10)).withDayOfMonth(1 + rnd.nextInt(28));
                r.setTempStartDate(start);
                r.setTempEndDate(today.plusMonths(1 + rnd.nextInt(away ? 9 : 12)).withDayOfMonth(1 + rnd.nextInt(28)));
                if (r.getTempNote() == null) {
                    r.setTempNote(pick(rnd, away ? AWAY_NOTES : TENANT_NOTES));
                }
                touched = true;
            }
            if (touched) {
                changed++;
            }
        }
        return changed;
    }

    /** "Nguyễn Thị Lan" -> Nữ; không đoán được thì trả về null. */
    static String genderOf(String fullName) {
        String[] parts = fullName == null ? new String[0] : fullName.trim().split("\\s+");
        for (int i = 1; i < parts.length - 1; i++) {
            if (MALE_MIDDLE.contains(parts[i])) return MALE;
            if (FEMALE_MIDDLE.contains(parts[i])) return FEMALE;
        }
        return null;
    }

    // ------------------------------ Tài khoản ------------------------------

    /** Tài khoản chủ hộ lấy CCCD, giới tính từ nhân khẩu "Chủ hộ"; khoảng 2/3 tài khoản có ảnh đại diện. */
    private int fillUsers() {
        Map<Long, Resident> heads = residentRepository.findAll().stream()
                .filter(Resident::isHeadOfHousehold)
                .collect(Collectors.toMap(r -> r.getApartment().getId(), Function.identity(), (a, b) -> a));
        int changed = 0;
        for (User user : userRepository.findAll()) {
            if (user.getRole() != Role.USER || user.getApartment() == null) {
                continue;
            }
            Resident head = heads.get(user.getApartment().getId());
            boolean same = head != null && head.getFullName().equalsIgnoreCase(String.valueOf(user.getFullName()));
            boolean touched = false;
            if (same && user.getIdCard() == null && head.getIdCard() != null) {
                user.setIdCard(head.getIdCard());
                touched = true;
            }
            if (user.getGender() == null) {
                String gender = same && head.getGender() != null ? head.getGender() : genderOf(user.getFullName());
                if (gender != null) {
                    user.setGender(gender);
                    touched = true;
                }
            }
            if (user.getAvatarUrl() == null && random(user.getUsername() + "/avatar").nextInt(3) != 0) {
                String url = writeImage(FileStorageService.AVATARS_FOLDER, "seed_avatar_" + user.getUsername(), avatar(user));
                if (url != null) {
                    user.setAvatarUrl(url);
                    touched = true;
                }
            }
            if (touched) {
                changed++;
            }
        }
        return changed;
    }

    // ------------------------------ Ảnh chuyển khoản ------------------------------

    /**
     * Hóa đơn tháng hiện tại: một số hộ đã gửi ảnh chuyển khoản nhưng chưa được xác nhận (chưa đóng / đóng 1 phần),
     * một số hộ nộp đủ bằng chuyển khoản thì giữ lại ảnh để đối chiếu.
     */
    private int fillPaymentProofs() {
        if (billRepository.existsByPaymentProofUrlIsNotNull()) {
            return 0;
        }
        LocalDate monthStart = LocalDate.now().withDayOfMonth(1);
        Map<Long, List<Payment>> paymentsByBill = paymentRepository.findForReport(null).stream()
                .collect(Collectors.groupingBy(p -> p.getBill().getId()));
        int count = 0;
        for (Bill bill : billRepository.search(null, null, null)) {
            FeePeriod period = bill.getFeePeriod();
            if (period.getStartDate().isBefore(monthStart) || bill.getAmountDue() == null) {
                continue;
            }
            Random rnd = random(bill.getApartment().getApartmentCode() + "/proof/" + period.getId());
            List<Payment> paid = paymentsByBill.getOrDefault(bill.getId(), List.of());
            Payment transfer = paid.stream().filter(p -> "Chuyển khoản".equals(p.getNote())).findFirst().orElse(null);
            boolean pending = bill.getStatus() != BillStatus.PAID && rnd.nextInt(8) == 0;
            boolean confirmed = transfer != null && rnd.nextInt(3) == 0;
            if (!pending && !confirmed) {
                continue;
            }
            BigDecimal amount = pending ? bill.getRemaining() : transfer.getAmountPaid();
            LocalDate date = pending ? LocalDate.now().minusDays(rnd.nextInt(3)) : transfer.getPaymentDate();
            String url = writeImage(FileStorageService.PAYMENT_PROOFS_FOLDER, "seed_bill_" + bill.getId(),
                    transferReceipt(bill, amount, date));
            if (url == null) {
                break;
            }
            bill.setPaymentProofUrl(url);
            bill.setPaymentProofUploadedAt(notAfterNow(date.atTime(19, rnd.nextInt(60))));
            if (pending) {
                bill.addNote("Cư dân đã gửi ảnh chứng từ chuyển khoản");
            }
            count++;
        }
        return count;
    }

    // ------------------------------ Phản ánh ------------------------------

    private int seedFeedbacks() {
        List<User> owners = residentAccounts();
        String admin = adminUsername();
        List<Feedback> list = new ArrayList<>();
        for (int i = 0; i < FEEDBACKS.length && !owners.isEmpty(); i++) {
            User owner = owners.get((i * 7) % owners.size());
            String[] f = FEEDBACKS[i];
            Feedback feedback = new Feedback();
            feedback.setApartment(owner.getApartment());
            feedback.setUsername(owner.getUsername());
            feedback.setCategory(f[0]);
            feedback.setTitle(f[1]);
            feedback.setContent(f[2]);
            LocalDateTime created = LocalDate.now().minusDays(2L + i * 3L).atTime(8 + i % 12, (i * 13) % 60);
            feedback.setCreatedAt(notAfterNow(created));
            if (f[3] != null) {
                feedback.setStatus("RESOLVED");
                feedback.setAdminReply(f[3]);
                feedback.setResolvedBy(admin);
                feedback.setResolvedAt(notAfterNow(created.plusDays(1).plusHours(2)));
            }
            list.add(feedback);
        }
        feedbackRepository.saveAll(list);
        return list.size();
    }

    // ------------------------------ Thông báo ------------------------------

    /** Chào mừng, nhắc nộp các khoản còn thiếu của tháng này và báo phản ánh đã được xử lý. */
    private int seedNotifications() {
        LocalDate today = LocalDate.now();
        LocalDate monthStart = today.withDayOfMonth(1);
        Map<Long, List<Bill>> unpaid = billRepository.search(null, null, null).stream()
                .filter(b -> b.getAmountDue() != null && b.getStatus() != BillStatus.PAID)
                .filter(b -> !b.getFeePeriod().getStartDate().isBefore(monthStart))
                .collect(Collectors.groupingBy(b -> b.getApartment().getId()));
        Map<String, List<Feedback>> resolved = feedbackRepository.findAllWithApartment("RESOLVED").stream()
                .collect(Collectors.groupingBy(Feedback::getUsername));

        List<Notification> list = new ArrayList<>();
        for (User user : residentAccounts()) {
            Random rnd = random(user.getUsername() + "/notifications");
            list.add(notification(user, "Chào mừng đến với BlueMoon",
                    "Tài khoản của căn hộ " + user.getApartment().getApartmentCode()
                            + " đã sẵn sàng. Bạn có thể xem hóa đơn, nộp phí và gửi phản ánh ngay trên ứng dụng.",
                    user.getCreatedAt() == null ? monthStart.minusMonths(2).atTime(9, 0) : user.getCreatedAt(), true));
            for (Bill bill : unpaid.getOrDefault(user.getApartment().getId(), List.of())) {
                FeePeriod period = bill.getFeePeriod();
                list.add(notification(user, "Nhắc nộp " + period.getFeeType().getName() + " - " + period.getName(),
                        "Căn hộ " + user.getApartment().getApartmentCode() + " còn thiếu " + money(bill.getRemaining())
                                + " (hạn " + period.getEndDate() + "). Vui lòng thanh toán sớm.",
                        today.minusDays(rnd.nextInt(4)).atTime(8, 30), rnd.nextBoolean()));
            }
            for (Feedback feedback : resolved.getOrDefault(user.getUsername(), List.of())) {
                list.add(notification(user, "Phản ánh đã được xử lý",
                        "Ban quản trị đã trả lời phản ánh \"" + feedback.getTitle() + "\" của bạn.",
                        feedback.getResolvedAt(), rnd.nextBoolean()));
            }
        }
        notificationRepository.saveAll(list);
        return list.size();
    }

    private static Notification notification(User user, String title, String message, LocalDateTime createdAt, boolean read) {
        Notification n = new Notification();
        n.setUser(user);
        n.setTitle(title.length() > 200 ? title.substring(0, 200) : title);
        n.setMessage(message.length() > 500 ? message.substring(0, 500) : message);
        n.setRead(read);
        n.setCreatedAt(notAfterNow(createdAt));
        return n;
    }

    // ------------------------------ Nhật ký thao tác ------------------------------

    /** Lịch sử thu tiền / hoàn tiền dựng lại từ bảng payments, kèm việc tạo đợt thu và xử lý phản ánh. */
    private int seedActivityLogs() {
        List<ActivityLog> list = new ArrayList<>();
        String admin = adminUsername();
        Set<Long> periods = new HashSet<>();
        for (Payment payment : paymentRepository.findForReport(null)) {
            Bill bill = payment.getBill();
            FeePeriod period = bill.getFeePeriod();
            if (periods.add(period.getId())) {
                list.add(activity(admin, "CREATE", "PAYMENT", "Tạo đợt thu " + period.getFeeType().getName() + " - " + period.getName(),
                        period.getStartDate().atTime(8, 0)));
            }
            boolean refund = payment.getAmountPaid().signum() < 0;
            Random rnd = random("log/" + payment.getId());
            list.add(activity(payment.getCollector().getUsername(), refund ? "REFUND" : "PAY", "PAYMENT",
                    (refund ? "Hoàn " : "Thu ") + money(payment.getAmountPaid().abs()) + " " + period.getFeeType().getName()
                            + " (" + period.getName() + ") căn " + bill.getApartment().getApartmentCode(),
                    payment.getPaymentDate().atTime(LocalTime.of(8 + rnd.nextInt(10), rnd.nextInt(60)))));
        }
        for (Feedback feedback : feedbackRepository.findAllWithApartment(null)) {
            list.add(activity(feedback.getUsername(), "CREATE", "FEEDBACK",
                    "Căn hộ " + feedback.getApartment().getApartmentCode() + " gửi phản ánh: " + feedback.getTitle(),
                    feedback.getCreatedAt()));
            if (feedback.getResolvedAt() != null) {
                list.add(activity(feedback.getResolvedBy(), "UPDATE", "FEEDBACK",
                        "Trả lời phản ánh: " + feedback.getTitle(), feedback.getResolvedAt()));
            }
        }
        activityLogRepository.saveAll(list);
        return list.size();
    }

    private static ActivityLog activity(String username, String action, String targetType, String description, LocalDateTime at) {
        ActivityLog log = new ActivityLog();
        log.setUsername(username == null ? "system" : username);
        log.setAction(action);
        log.setTargetType(targetType);
        log.setDescription(description.length() > 255 ? description.substring(0, 255) : description);
        log.setCreatedAt(notAfterNow(at));
        return log;
    }

    // ------------------------------ Ảnh mẫu ------------------------------

    /** Ghi ảnh PNG vào image/{folder}; lỗi (VD: máy không vẽ được ảnh) thì bỏ qua, trả về null. */
    private String writeImage(String folder, String name, BufferedImage image) {
        if (image == null) {
            return null;
        }
        String filename = name.replaceAll("[^A-Za-z0-9_-]", "") + ".png";
        Path file = fileStorageService.getRootDir().resolve(folder).resolve(filename);
        try {
            Files.createDirectories(file.getParent());
            ImageIO.write(image, "png", file.toFile());
            return "/images/" + folder + "/" + filename;
        } catch (IOException e) {
            log.warn("ExtraDataSeeder: không ghi được ảnh mẫu {}: {}", file, e.getMessage());
            return null;
        }
    }

    /** Ảnh đại diện: chữ cái đầu của tên trên nền màu. */
    private static BufferedImage avatar(User user) {
        try {
            BufferedImage img = new BufferedImage(256, 256, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = start(img, AVATAR_COLORS[Math.floorMod(user.getUsername().hashCode(), AVATAR_COLORS.length)]);
            String[] parts = String.valueOf(user.getFullName()).trim().split("\\s+");
            String initials = (parts.length > 1 ? parts[parts.length - 2].substring(0, 1) : "")
                    + parts[parts.length - 1].substring(0, 1);
            g.setColor(Color.WHITE);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 104));
            center(g, initials.toUpperCase(Locale.ROOT), 128, 165);
            g.dispose();
            return img;
        } catch (RuntimeException | Error e) {
            return null; // VD: thiếu font / không có môi trường đồ họa
        }
    }

    /** Ảnh biên lai chuyển khoản, ghi rõ là ảnh mẫu do hệ thống tạo. */
    private static BufferedImage transferReceipt(Bill bill, BigDecimal amount, LocalDate date) {
        try {
            BufferedImage img = new BufferedImage(540, 760, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = start(img, Color.WHITE);
            g.setColor(new Color(0x0B6E4F));
            g.fillRect(0, 0, 540, 120);
            g.setColor(Color.WHITE);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 30));
            center(g, "Chuyển khoản thành công", 270, 75);
            g.setColor(new Color(0x0B6E4F));
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 44));
            center(g, money(amount), 270, 200);
            FeePeriod period = bill.getFeePeriod();
            String[][] rows = {
                    {"Ngày giao dịch", date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))},
                    {"Người nhận", "BQL CHUNG CU BLUEMOON"},
                    {"Căn hộ", bill.getApartment().getApartmentCode()},
                    {"Khoản thu", period.getFeeType().getName()},
                    {"Đợt thu", period.getName()},
                    {"Nội dung", bill.getApartment().getApartmentCode() + " nop phi"},
            };
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 22));
            int y = 290;
            for (String[] row : rows) {
                g.setColor(Color.GRAY);
                g.drawString(row[0], 40, y);
                g.setColor(Color.DARK_GRAY);
                g.drawString(row[1], 500 - g.getFontMetrics().stringWidth(row[1]), y);
                g.setColor(new Color(0xEEEEEE));
                g.drawLine(40, y + 18, 500, y + 18);
                y += 62;
            }
            g.setColor(new Color(0xCF1322));
            g.setFont(new Font(Font.SANS_SERIF, Font.ITALIC, 20));
            center(g, "Ảnh mẫu do hệ thống tạo để thử nghiệm", 270, 720);
            g.dispose();
            return img;
        } catch (RuntimeException | Error e) {
            return null;
        }
    }

    private static Graphics2D start(BufferedImage img, Color background) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(background);
        g.fillRect(0, 0, img.getWidth(), img.getHeight());
        return g;
    }

    private static void center(Graphics2D g, String text, int x, int y) {
        g.drawString(text, x - g.getFontMetrics().stringWidth(text) / 2, y);
    }

    // ------------------------------------------------------------------

    private List<User> residentAccounts() {
        return userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.USER && u.getApartment() != null)
                .sorted(Comparator.comparing(User::getUsername))
                .toList();
    }

    private String adminUsername() {
        return userRepository.search(Role.ADMIN, null, null).stream().map(User::getUsername).findFirst().orElse("admin");
    }

    /** 1130000 -> "1.130.000đ" */
    private static String money(BigDecimal amount) {
        return String.format(Locale.GERMANY, "%,.0fđ", amount);
    }

    private static LocalDateTime notAfterNow(LocalDateTime at) {
        LocalDateTime now = LocalDateTime.now();
        return at.isAfter(now) ? now : at;
    }

    private static Random random(String key) {
        return new Random(key.hashCode() * 2_654_435_761L);
    }

    private static String pick(Random rnd, String[] values) {
        return values[rnd.nextInt(values.length)];
    }
}
