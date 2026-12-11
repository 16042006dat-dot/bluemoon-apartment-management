package com.bluemoon.backend.service;

import com.bluemoon.backend.exception.BadRequestException;
import com.bluemoon.backend.exception.TooManyRequestsException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tạo, gửi (qua Gmail) và kiểm tra mã OTP 6 số khi đăng ký tài khoản và khi quên mật khẩu.
 * Mã lưu trong bộ nhớ: hết hạn sau vài phút, sai quá 5 lần thì hủy, 60 giây mới được xin mã mới.
 * Nếu chưa cấu hình MAIL_USERNAME thì chỉ in mã ra log (để dev/test không cần Gmail).
 */
@Slf4j
@Service
public class OtpService {

    private static final int MAX_ATTEMPTS = 5;
    private static final Duration RESEND_COOLDOWN = Duration.ofSeconds(60);

    private record OtpEntry(String code, Instant expiresAt, Instant sentAt, int attempts) {}

    private final Map<String, OtpEntry> store = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();
    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final String mailFrom;
    private final Duration ttl;

    public OtpService(ObjectProvider<JavaMailSender> mailSenderProvider,
                      @Value("${spring.mail.username:}") String mailFrom,
                      @Value("${bluemoon.otp.expiration-minutes:5}") long expirationMinutes) {
        this.mailSenderProvider = mailSenderProvider;
        this.mailFrom = mailFrom;
        this.ttl = Duration.ofMinutes(expirationMinutes);
    }

    /** Sinh mã mới và gửi tới email. */
    public void sendOtp(String rawEmail) {
        String email = normalize(rawEmail);
        Instant now = Instant.now();

        OtpEntry old = store.get(email);
        if (old != null && old.sentAt().plus(RESEND_COOLDOWN).isAfter(now)) {
            long wait = Duration.between(now, old.sentAt().plus(RESEND_COOLDOWN)).toSeconds() + 1;
            throw new TooManyRequestsException("Vui lòng đợi " + wait + " giây rồi xin mã mới");
        }

        String code = String.format("%06d", random.nextInt(1_000_000));
        deliver(email, code);
        store.put(email, new OtpEntry(code, now.plus(ttl), now, 0));
    }

    /** Kiểm tra mã; đúng thì xóa luôn (mỗi mã chỉ dùng 1 lần), sai thì ném lỗi. */
    public void verifyOtp(String rawEmail, String otp) {
        String email = normalize(rawEmail);
        OtpEntry entry = store.get(email);
        if (entry == null || entry.expiresAt().isBefore(Instant.now())) {
            store.remove(email);
            throw new BadRequestException("Mã OTP đã hết hạn hoặc chưa được gửi, vui lòng xin mã mới");
        }
        if (otp == null || !entry.code().equals(otp.trim())) {
            int attempts = entry.attempts() + 1;
            if (attempts >= MAX_ATTEMPTS) {
                store.remove(email);
                throw new BadRequestException("Nhập sai mã OTP quá " + MAX_ATTEMPTS + " lần, vui lòng xin mã mới");
            }
            store.put(email, new OtpEntry(entry.code(), entry.expiresAt(), entry.sentAt(), attempts));
            throw new BadRequestException("Mã OTP không đúng (còn " + (MAX_ATTEMPTS - attempts) + " lần thử)");
        }
        store.remove(email);
    }

    private void deliver(String email, String code) {
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null || mailFrom == null || mailFrom.isBlank()) {
            log.warn("[DEV] Chưa cấu hình MAIL_USERNAME, mã OTP cho {} là: {}", email, code);
            return;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailFrom);
        message.setTo(email);
        message.setSubject("[BlueMoon] Mã xác thực OTP");
        message.setText("Mã OTP của bạn là: " + code + "\n\n"
                + "Mã có hiệu lực trong " + ttl.toMinutes() + " phút. "
                + "Không chia sẻ mã này cho bất kỳ ai.\n\nBan quản lý chung cư BlueMoon");
        try {
            sender.send(message);
        } catch (MailException e) {
            log.error("Gửi email OTP tới {} thất bại: {}", email, e.getMessage());
            throw new BadRequestException("Không gửi được email, vui lòng kiểm tra lại địa chỉ email");
        }
    }

    private static String normalize(String email) {
        if (email == null || !email.trim().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new BadRequestException("Email không hợp lệ");
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
