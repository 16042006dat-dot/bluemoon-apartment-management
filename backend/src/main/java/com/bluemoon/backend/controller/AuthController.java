package com.bluemoon.backend.controller;

import com.bluemoon.backend.dto.LoginRequest;
import com.bluemoon.backend.dto.LoginResponse;
import com.bluemoon.backend.dto.UserResponse;
import com.bluemoon.backend.exception.UnauthorizedException;
import com.bluemoon.backend.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

/**
 * API đăng nhập.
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
