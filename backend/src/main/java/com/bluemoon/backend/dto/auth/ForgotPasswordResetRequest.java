package com.bluemoon.backend.dto.auth;

import com.bluemoon.backend.validation.StrongPassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Đặt lại mật khẩu khi quên mật khẩu bằng mã OTP qua email. */
public record ForgotPasswordResetRequest(
        @NotBlank(message = "Email không được để trống")
        @Email(message = "Email không hợp lệ")
        String email,

        @NotBlank(message = "Mã OTP không được để trống")
        @Pattern(regexp = "^[0-9]{6}$", message = "Mã OTP gồm 6 chữ số")
        String otp,

        @StrongPassword
        String newPassword
) {}
