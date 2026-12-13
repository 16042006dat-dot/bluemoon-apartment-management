package com.bluemoon.backend.service;

import com.bluemoon.backend.config.JwtUtils;
import com.bluemoon.backend.dto.auth.ForgotPasswordResetRequest;
import com.bluemoon.backend.dto.auth.LoginRequest;
import com.bluemoon.backend.dto.auth.LoginResponse;
import com.bluemoon.backend.dto.auth.RegisterRequest;
import com.bluemoon.backend.dto.user.UserSummary;
import com.bluemoon.backend.entity.Apartment;
import com.bluemoon.backend.entity.User;
import com.bluemoon.backend.enums.Role;
import com.bluemoon.backend.exception.BadRequestException;
import com.bluemoon.backend.exception.ConflictException;
import com.bluemoon.backend.exception.NotFoundException;
import com.bluemoon.backend.exception.UnauthorizedException;
import com.bluemoon.backend.mapper.UserMapper;
import com.bluemoon.backend.repository.ApartmentRepository;
import com.bluemoon.backend.repository.UserRepository;
import com.bluemoon.backend.util.SearchUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Locale;

/** Đăng nhập (cấp JWT Token) và cư dân tự đăng ký tài khoản (xác thực email bằng OTP). */
@Service
@RequiredArgsConstructor
public class AuthService {

    /** Dùng chung 1 thông báo để không lộ username nào tồn tại. */
    private static final String INVALID_CREDENTIALS = "Sai tên đăng nhập hoặc mật khẩu";

    private final UserRepository userRepository;
    private final ApartmentRepository apartmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final OtpService otpService;
    private final JwtUtils jwtUtils;
    private final UserMapper mapper;
    private final UserService userService;
    private final ActivityLogService activityLogService;

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        String username = SearchUtil.trimToNull(request.username());
        if (username == null || SearchUtil.trimToNull(request.password()) == null) {
            throw new BadRequestException("Vui lòng nhập tên đăng nhập và mật khẩu");
        }
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UnauthorizedException(INVALID_CREDENTIALS));
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new UnauthorizedException(INVALID_CREDENTIALS);
        }
        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new UnauthorizedException("Tài khoản đã bị khóa hoặc đang chờ Ban quản lý duyệt");
        }
        String token = jwtUtils.generateToken(user.getUsername(), user.getRole().name());
        return new LoginResponse(token, "Bearer", jwtUtils.getExpirationMs(), userService.toProfileSummary(user));
    }

    /** Đăng ký bước 1: gửi mã OTP tới email (từ chối nếu email đã có tài khoản). */
    public void sendRegisterOtp(String email) {
        if (userRepository.existsByEmail(email.trim().toLowerCase(Locale.ROOT))) {
            throw new ConflictException("Email đã được dùng cho một tài khoản khác");
        }
        otpService.sendOtp(email);
    }

    /**
     * Đăng ký bước 2: kiểm tra OTP rồi tạo tài khoản cư dân gắn với căn hộ.
     * Tài khoản mới ở trạng thái CHỜ DUYỆT (enabled = false), Admin mở khóa mới đăng nhập được.
     */
    @Transactional
    public UserSummary register(RegisterRequest request) {
        String username = request.username().trim();
        if (userRepository.existsByUsername(username)) {
            throw new ConflictException("Tên đăng nhập đã tồn tại: " + username);
        }
        String code = request.apartmentCode().trim().toUpperCase(Locale.ROOT);
        Apartment apartment = apartmentRepository.findByApartmentCode(code)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy căn hộ có mã " + code));
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        otpService.verifyOtp(email, request.otp());

        User user = new User();
        user.setUsername(username);
        user.setFullName(SearchUtil.trimToNull(request.fullName()));
        user.setEmail(email);
        user.setRole(Role.USER);
        user.setApartment(apartment);
        user.setEnabled(false);
        user.setPassword(passwordEncoder.encode(request.password()));
        return mapper.toSummary(userRepository.save(user));
    }

    /** Thông tin tài khoản đang đăng nhập. */
    @Transactional(readOnly = true)
    public UserSummary getProfile(String username) {
        return userRepository.findByUsername(username)
                .map(userService::toProfileSummary)
                .orElseThrow(() -> new UnauthorizedException("Tài khoản không tồn tại"));
    }

    /** Quên mật khẩu bước 1: gửi mã OTP tới email đã đăng ký. */
    @Transactional(readOnly = true)
    public void sendForgotPasswordOtp(String email) {
        otpService.sendOtp(findByEmail(email).getEmail());
    }

    /** Quên mật khẩu bước 2: xác thực OTP và đặt lại mật khẩu mới. Tài khoản đang bị khóa vẫn bị khóa. */
    @Transactional
    public void resetPassword(ForgotPasswordResetRequest request) {
        User user = findByEmail(request.email());
        otpService.verifyOtp(user.getEmail(), request.otp());
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        activityLogService.recordForUser(user.getUsername(), "RESET_PASSWORD", "AUTH",
                "Đặt lại mật khẩu qua OTP email");
    }

    private User findByEmail(String rawEmail) {
        String email = rawEmail.trim().toLowerCase(Locale.ROOT);
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản nào gắn với email " + email));
    }
}
