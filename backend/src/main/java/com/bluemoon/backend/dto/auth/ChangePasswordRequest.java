package com.bluemoon.backend.dto.auth;

import com.bluemoon.backend.validation.StrongPassword;
import jakarta.validation.constraints.NotBlank;

/** Người dùng tự đổi mật khẩu: PUT /api/auth/password. */
public record ChangePasswordRequest(
        @NotBlank(message = "Nhập mật khẩu hiện tại")
        String currentPassword,

        @StrongPassword
        String newPassword
) {}
