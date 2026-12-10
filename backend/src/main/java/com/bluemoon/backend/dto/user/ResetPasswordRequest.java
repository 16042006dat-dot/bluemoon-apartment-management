package com.bluemoon.backend.dto.user;

import com.bluemoon.backend.validation.StrongPassword;

/** Admin đổi mật khẩu cho tài khoản khác. */
public record ResetPasswordRequest(@StrongPassword String newPassword) {}
