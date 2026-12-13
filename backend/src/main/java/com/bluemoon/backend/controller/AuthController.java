package com.bluemoon.backend.controller;

import com.bluemoon.backend.dto.auth.ChangeEmailRequest;
import com.bluemoon.backend.dto.auth.ChangePasswordRequest;
import com.bluemoon.backend.dto.auth.ForgotPasswordResetRequest;
import com.bluemoon.backend.dto.auth.LoginRequest;
import com.bluemoon.backend.dto.auth.LoginResponse;
import com.bluemoon.backend.dto.auth.ProfileUpdateRequest;
import com.bluemoon.backend.dto.auth.RegisterRequest;
import com.bluemoon.backend.dto.auth.SendOtpRequest;
import com.bluemoon.backend.dto.user.UserSummary;
import com.bluemoon.backend.service.AuthService;
import com.bluemoon.backend.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.security.core.Authentication;
import java.util.Map;

/** API đăng nhập, đăng ký (xác thực email bằng OTP) và tự đổi mật khẩu. */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final UserService userService;

    @PostMapping("/login")
    public LoginResponse login(@RequestBody LoginRequest request) {
        return authService.login(request);
    }

    /** Gửi mã OTP 6 số tới email. */
    @PostMapping("/register/send-otp")
    public Map<String, String> sendRegisterOtp(@Valid @RequestBody SendOtpRequest request) {
        authService.sendRegisterOtp(request.email());
        return Map.of("message", "Đã gửi mã OTP tới email, mã có hiệu lực trong vài phút");
    }

    /** Tạo tài khoản cư dân, chờ Admin duyệt. */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserSummary register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    /** Thông tin tài khoản đang đăng nhập (SecurityConfig đã bắt buộc có Token). */
    @GetMapping("/me")
    public UserSummary me(Authentication authentication) {
        return authService.getProfile(authentication.getName());
    }

    /** Tự cập nhật họ tên, CCCD và giới tính của tài khoản đang đăng nhập. */
    @PutMapping("/me")
    public UserSummary updateProfile(@Valid @RequestBody ProfileUpdateRequest request, Authentication authentication) {
        return userService.updateOwnProfile(authentication.getName(), request);
    }

    /** Tải ảnh đại diện mới lưu vào thư mục image/avatars. */
    @PostMapping(value = "/me/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UserSummary uploadAvatar(@RequestParam("file") MultipartFile file, Authentication authentication) {
        return userService.uploadOwnAvatar(authentication.getName(), file);
    }

    /** Xóa ảnh đại diện hiện tại. */
    @DeleteMapping("/me/avatar")
    public UserSummary deleteAvatar(Authentication authentication) {
        return userService.deleteOwnAvatar(authentication.getName());
    }

    /** Đổi email bước 1: gửi mã OTP 6 số tới địa chỉ email mới. */
    @PostMapping("/me/email/send-otp")
    public Map<String, String> sendChangeEmailOtp(@Valid @RequestBody SendOtpRequest request,
                                                  Authentication authentication) {
        userService.sendChangeEmailOtp(authentication.getName(), request.email());
        return Map.of("message", "Đã gửi mã OTP tới email mới, vui lòng kiểm tra hộp thư (hoặc log dev)");
    }

    /** Đổi email bước 2: xác thực mã OTP và lưu email mới. */
    @PutMapping("/me/email")
    public UserSummary confirmChangeEmail(@Valid @RequestBody ChangeEmailRequest request,
                                          Authentication authentication) {
        return userService.confirmChangeEmail(authentication.getName(), request.email(), request.otp());
    }

    /** Tự đổi mật khẩu, dùng cho mọi vai trò. */
    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@Valid @RequestBody ChangePasswordRequest request, Authentication authentication) {
        userService.changeOwnPassword(authentication.getName(), request.currentPassword(), request.newPassword());
    }

    /** Quên mật khẩu bước 1: gửi mã OTP tới email. */
    @PostMapping("/forgot-password/send-otp")
    public Map<String, String> sendForgotPasswordOtp(@Valid @RequestBody SendOtpRequest request) {
        authService.sendForgotPasswordOtp(request.email());
        return Map.of("message", "Đã gửi mã OTP đặt lại mật khẩu tới email");
    }

    /** Quên mật khẩu bước 2: xác thực OTP và đặt lại mật khẩu mới. */
    @PostMapping("/forgot-password/reset")
    public Map<String, String> resetPassword(@Valid @RequestBody ForgotPasswordResetRequest request) {
        authService.resetPassword(request);
        return Map.of("message", "Đặt lại mật khẩu thành công, bạn có thể đăng nhập bằng mật khẩu mới");
    }
}
