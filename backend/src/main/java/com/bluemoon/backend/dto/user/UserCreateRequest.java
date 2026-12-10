package com.bluemoon.backend.dto.user;

import com.bluemoon.backend.enums.Role;
import com.bluemoon.backend.validation.StrongPassword;
import com.bluemoon.backend.validation.UniqueEmail;
import jakarta.validation.constraints.*;

/** Admin tạo tài khoản. Role USER bắt buộc có apartmentId. */
public record UserCreateRequest(
        @NotBlank(message = "Tên đăng nhập không được để trống")
        @Size(min = 3, max = 50, message = "Tên đăng nhập từ 3 đến 50 ký tự")
        @Pattern(regexp = "^[a-zA-Z0-9._]*$", message = "Tên đăng nhập chỉ gồm chữ không dấu, số, dấu chấm và gạch dưới")
        String username,

        @StrongPassword
        String password,

        @Size(max = 100, message = "Họ tên tối đa 100 ký tự")
        String fullName,

        @Email(message = "Email không hợp lệ")
        @Size(max = 100, message = "Email tối đa 100 ký tự")
        @UniqueEmail
        String email,

        Role role,
        Long apartmentId
) {}
