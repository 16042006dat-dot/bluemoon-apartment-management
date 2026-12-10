package com.bluemoon.backend.service;

import com.bluemoon.backend.entity.User;
import com.bluemoon.backend.enums.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/** Nơi duy nhất ghi mật khẩu vào User, để bản BCrypt và bản mã hóa luôn khớp nhau. */
@Service
@RequiredArgsConstructor
public class PasswordService {

    private final PasswordEncoder passwordEncoder;
    private final PasswordVault passwordVault;

    /** Gọi sau khi đã đặt role: chỉ tài khoản cư dân mới lưu bản mã hóa để Admin xem. */
    public void setPassword(User user, String rawPassword) {
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setPasswordEncrypted(user.getRole() == Role.USER ? passwordVault.encrypt(rawPassword) : null);
    }

    public boolean matches(User user, String rawPassword) {
        return passwordEncoder.matches(rawPassword, user.getPassword());
    }

    public String reveal(User user) {
        return passwordVault.decrypt(user.getPasswordEncrypted());
    }
}
