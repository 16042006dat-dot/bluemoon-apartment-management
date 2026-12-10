package com.bluemoon.backend.service;

import com.bluemoon.backend.exception.BadRequestException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Mã hóa / giải mã mật khẩu cư dân (AES-256-GCM) để Admin xem lại được.
 * Đăng nhập vẫn dùng BCrypt; bản mã hóa này chỉ phục vụ nút "Xem mật khẩu".
 * Khóa lấy từ PASSWORD_VIEW_KEY trong .env. Ai có cả khóa lẫn Database sẽ đọc được mật khẩu,
 * nên phải giữ khóa như giữ JWT_SECRET. Để trống khóa = tắt tính năng, không lưu bản mã hóa.
 */
@Slf4j
@Component
public class PasswordVault {

    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int MIN_KEY_LENGTH = 32;
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;

    private final SecureRandom random = new SecureRandom();
    private final SecretKey key;

    public PasswordVault(@Value("${bluemoon.password-view.key:}") String secret) {
        if (secret.isBlank()) {
            key = null;
            log.warn("PASSWORD_VIEW_KEY trống trong .env -> Admin không xem được mật khẩu cư dân (vẫn đổi được)");
            return;
        }
        if (secret.length() < MIN_KEY_LENGTH) {
            throw new IllegalStateException("PASSWORD_VIEW_KEY phải có ít nhất " + MIN_KEY_LENGTH + " ký tự");
        }
        try {
            key = new SecretKeySpec(MessageDigest.getInstance("SHA-256")
                    .digest(secret.getBytes(StandardCharsets.UTF_8)), "AES");
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    public boolean isEnabled() {
        return key != null;
    }

    /** Trả về null nếu tính năng đang tắt. */
    public String encrypt(String password) {
        if (!isEnabled()) {
            return null;
        }
        try {
            byte[] iv = new byte[IV_BYTES];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(password.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(
                    ByteBuffer.allocate(iv.length + encrypted.length).put(iv).put(encrypted).array());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Không mã hóa được mật khẩu", e);
        }
    }

    public String decrypt(String stored) {
        if (!isEnabled()) {
            throw new BadRequestException("Chưa bật xem mật khẩu: cần đặt PASSWORD_VIEW_KEY trong .env");
        }
        if (stored == null) {
            throw new BadRequestException("Tài khoản này chưa lưu mật khẩu xem lại, hãy đặt mật khẩu mới");
        }
        try {
            byte[] data = Base64.getDecoder().decode(stored);
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, data, 0, IV_BYTES));
            return new String(cipher.doFinal(data, IV_BYTES, data.length - IV_BYTES), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException e) {
            throw new BadRequestException("Không giải mã được (PASSWORD_VIEW_KEY đã bị đổi), hãy đặt mật khẩu mới");
        }
    }
}
