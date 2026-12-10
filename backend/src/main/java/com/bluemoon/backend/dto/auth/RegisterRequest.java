package com.bluemoon.backend.dto.auth;

import com.bluemoon.backend.validation.ApartmentCode;
import com.bluemoon.backend.validation.StrongPassword;
import com.bluemoon.backend.validation.UniqueEmail;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body của POST /api/auth/register (cư dân tự đăng ký).
 * otp: mã 6 số được gửi tới email; apartmentCode: mã căn hộ đang ở (vd A1203).
 */
public record RegisterRequest(
        @NotBlank(message = "Tên đăng nhập không được để trống")
        @Size(min = 3, max = 50, message = "Tên đăng nhập từ 3 đến 50 ký tự")
        @Pattern(regexp = "^[a-zA-Z0-9._]*$", message = "Tên đăng nhập chỉ gồm chữ không dấu, số, dấu chấm và gạch dưới")
        String username,

        @StrongPassword
        String password,

        @Size(max = 100, message = "Họ tên tối đa 100 ký tự")
        String fullName,

        @NotBlank(message = "Email không được để trống")
        @Email(message = "Email không hợp lệ")
        @UniqueEmail
        String email,

        @NotBlank(message = "Mã OTP không được để trống")
        @Pattern(regexp = "^[0-9]{6}$", message = "Mã OTP gồm 6 chữ số")
        String otp,

        @NotBlank(message = "Mã căn hộ không được để trống")
        @ApartmentCode
        String apartmentCode
) {}
