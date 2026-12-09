package com.bluemoon.backend.service;

import com.bluemoon.backend.config.JwtUtils;
import com.bluemoon.backend.dto.LoginRequest;
import com.bluemoon.backend.dto.RegisterRequest;
import com.bluemoon.backend.dto.LoginResponse;
import com.bluemoon.backend.dto.UserResponse;
import com.bluemoon.backend.entity.Apartment;
import com.bluemoon.backend.entity.User;
import com.bluemoon.backend.enums.Role;
import com.bluemoon.backend.exception.BadRequestException;
import com.bluemoon.backend.exception.ConflictException;
import com.bluemoon.backend.exception.NotFoundException;
import com.bluemoon.backend.repository.ApartmentRepository;
import com.bluemoon.backend.exception.UnauthorizedException;
import com.bluemoon.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/**
 * Đăng nhập (cấp JWT Token) và cư dân tự đăng ký tài khoản (xác thực email bằng OTP).
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    /** Dùng chung 1 thông báo để không lộ username nào tồn tại. */
    private static final String INVALID_CREDENTIALS = "Sai tên đăng nhập hoặc mật khẩu";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private static final int MIN_PASSWORD_LENGTH = 8;

    private final JwtUtils jwtUtils;
    private final ApartmentRepository apartmentRepository;
    private final OtpService otpService;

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
            throw new UnauthorizedException("Tài khoản đã bị khóa hoặc đang chờ Ban quản lý duyệt");
        }

        String token = jwtUtils.generateToken(user.getUsername(), user.getRole().name());
        return new LoginResponse(token, "Bearer", jwtUtils.getExpirationMs(), UserResponse.from(user));
    }

    // ----------------------------- Đăng ký -----------------------------

    /** Bước 1: gửi mã OTP tới email (từ chối nếu email đã có tài khoản). */
    public void sendRegisterOtp(String email) {
        if (isBlank(email)) {
            throw new BadRequestException("Vui lòng nhập email");
        }
        if (userRepository.existsByEmail(email.trim().toLowerCase(Locale.ROOT))) {
            throw new ConflictException("Email đã được dùng cho một tài khoản khác");
        }
        otpService.sendOtp(email);
    }

    /**
     * Bước 2: kiểm tra OTP rồi tạo tài khoản cư dân (USER) gắn với căn hộ.
     * Tài khoản mới ở trạng thái CHỜ DUYỆT (enabled = false), Admin mở khóa mới đăng nhập được.
     */
    @Transactional
    public UserResponse register(RegisterRequest request) {
        if (request == null || isBlank(request.username()) || isBlank(request.email())
                || isBlank(request.apartmentCode()) || isBlank(request.otp())) {
            throw new BadRequestException("Vui lòng nhập đủ tên đăng nhập, email, mã căn hộ và mã OTP");
        }
        if (request.password() == null || request.password().length() < MIN_PASSWORD_LENGTH) {
            throw new BadRequestException("Mật khẩu phải có ít nhất " + MIN_PASSWORD_LENGTH + " ký tự");
        }
        String username = request.username().trim();
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByUsername(username)) {
            throw new ConflictException("Tên đăng nhập đã tồn tại: " + username);
        }
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Email đã được dùng cho một tài khoản khác");
        }
        String code = request.apartmentCode().trim().toUpperCase(Locale.ROOT);
        Apartment apartment = apartmentRepository.findByApartmentCode(code)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy căn hộ có mã " + code));

        otpService.verifyOtp(email, request.otp());

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setFullName(isBlank(request.fullName()) ? null : request.fullName().trim());
        user.setEmail(email);
        user.setRole(Role.USER);
        user.setApartment(apartment);
        user.setEnabled(false);
        return UserResponse.from(userRepository.save(user));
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
