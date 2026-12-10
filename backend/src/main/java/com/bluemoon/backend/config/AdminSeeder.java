package com.bluemoon.backend.config;

import com.bluemoon.backend.entity.User;
import com.bluemoon.backend.enums.Role;
import com.bluemoon.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tạo tài khoản ADMIN đầu tiên khi khởi động (nếu DB chưa có ADMIN nào).
 *
 * Username/mật khẩu KHÔNG viết cứng trong code: lấy từ ADMIN_USERNAME, ADMIN_PASSWORD... trong file .env.
 * ADMIN_PASSWORD trống -> không tạo admin, chỉ ghi cảnh báo ra log.
 */
@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
public class AdminSeeder implements CommandLineRunner {

    private static final int MIN_PASSWORD_LENGTH = 8;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${bluemoon.admin.username}")
    private String username;

    @Value("${bluemoon.admin.password}")
    private String password;

    @Value("${bluemoon.admin.full-name}")
    private String fullName;

    @Value("${bluemoon.admin.email}")
    private String email;

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.existsByRole(Role.ADMIN)) {
            return;
        }
        if (password == null || password.isBlank()) {
            log.warn("AdminSeeder: chưa có tài khoản ADMIN và ADMIN_PASSWORD trống trong .env -> không tạo admin");
            return;
        }
        if (password.length() < MIN_PASSWORD_LENGTH) {
            log.warn("AdminSeeder: ADMIN_PASSWORD phải có ít nhất {} ký tự -> không tạo admin", MIN_PASSWORD_LENGTH);
            return;
        }
        if (userRepository.existsByUsername(username)) {
            log.warn("AdminSeeder: username '{}' đã được dùng bởi tài khoản khác -> không tạo admin", username);
            return;
        }

        User admin = new User();
        admin.setUsername(username);
        admin.setFullName(fullName);
        admin.setEmail(email == null || email.isBlank() ? null : email);
        admin.setRole(Role.ADMIN);
        admin.setPassword(passwordEncoder.encode(password));
        admin.setEnabled(true);
        userRepository.save(admin);
        log.info("AdminSeeder: đã tạo tài khoản ADMIN '{}'", username);
    }
}
