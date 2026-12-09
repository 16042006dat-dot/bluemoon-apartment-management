package com.bluemoon.backend.controller;

import com.bluemoon.backend.dto.LoginRequest;
import com.bluemoon.backend.dto.LoginResponse;
import com.bluemoon.backend.dto.RegisterRequest;
import com.bluemoon.backend.dto.SendOtpRequest;
import com.bluemoon.backend.dto.UserResponse;
import com.bluemoon.backend.exception.UnauthorizedException;
import com.bluemoon.backend.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * API đăng nhập và đăng ký tài khoản cư dân (xác thực email bằng OTP).
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /** POST /api/auth/login  { "username": "...", "password": "..." } -> { token, user, ... } */
    @PostMapping("/login")
    public LoginResponse login(@RequestBody LoginRequest request) {
        return authService.login(request);
    }

    /** POST /api/auth/register/send-otp  { "email": "..." } -> gửi mã OTP 6 số tới email. */
    @PostMapping("/register/send-otp")
    public Map<String, String> sendRegisterOtp(@Valid @RequestBody SendOtpRequest request) {
        authService.sendRegisterOtp(request == null ? null : request.email());
        return Map.of("message", "Đã gửi mã OTP tới email, mã có hiệu lực trong vài phút");
    }

    /** POST /api/auth/register  { username, password, fullName, email, otp, apartmentCode } -> tài khoản chờ duyệt. */
    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    /** GET /api/auth/me (kèm Token) -> thông tin tài khoản đang đăng nhập. */
    @GetMapping("/me")
    public UserResponse me() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            throw new UnauthorizedException("Chưa đăng nhập");
        }
        return authService.getProfile(auth.getName());
    }
}
