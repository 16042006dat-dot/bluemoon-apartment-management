package com.bluemoon.backend.service;

import com.bluemoon.backend.config.JwtUtils;
import com.bluemoon.backend.dto.LoginRequest;
import com.bluemoon.backend.dto.LoginResponse;
import com.bluemoon.backend.dto.UserResponse;
import com.bluemoon.backend.entity.User;
import com.bluemoon.backend.exception.BadRequestException;
import com.bluemoon.backend.exception.UnauthorizedException;
import com.bluemoon.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Đăng nhập: kiểm tra username/password, cấp JWT Token.
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    /** Dùng chung 1 thông báo để không lộ username nào tồn tại. */
    private static final String INVALID_CREDENTIALS = "Sai tên đăng nhập hoặc mật khẩu";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        if (request == null || isBlank(request.username()) || isBlank(request.password())) {
            throw new BadRequestException("Vui lòng nhập tên đăng nhập và mật khẩu");
        }

        User user = userRepository.findByUsername(request.username().trim())
                .orElseThrow(() -> new UnauthorizedException(INVALID_CREDENTIALS));
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new UnauthorizedException(INVALID_CREDENTIALS);
        }
        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new UnauthorizedException("Tài khoản đã bị khóa");
        }

        String token = jwtUtils.generateToken(user.getUsername(), user.getRole().name());
        return new LoginResponse(token, "Bearer", jwtUtils.getExpirationMs(), UserResponse.from(user));
    }

    /** Thông tin tài khoản đang đăng nhập. */
    @Transactional(readOnly = true)
    public UserResponse getProfile(String username) {
        return userRepository.findByUsername(username)
                .map(UserResponse::from)
                .orElseThrow(() -> new UnauthorizedException("Tài khoản không tồn tại"));
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
