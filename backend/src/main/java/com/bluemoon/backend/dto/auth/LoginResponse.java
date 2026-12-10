package com.bluemoon.backend.dto.auth;

import com.bluemoon.backend.dto.user.UserSummary;

/** Kết quả đăng nhập: Token + thông tin tài khoản. */
public record LoginResponse(
        String token,
        String tokenType,
        long expiresInMs,
        UserSummary user
) {}
