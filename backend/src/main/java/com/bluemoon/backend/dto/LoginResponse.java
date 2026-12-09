package com.bluemoon.backend.dto;

/** Kết quả đăng nhập: Token + thông tin tài khoản. */
public record LoginResponse(
        String token,
        String tokenType,
        long expiresInMs,
        UserResponse user
) {}
