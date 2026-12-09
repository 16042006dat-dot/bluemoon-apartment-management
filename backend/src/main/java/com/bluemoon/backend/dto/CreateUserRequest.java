package com.bluemoon.backend.dto;

import com.bluemoon.backend.enums.Role;
import com.bluemoon.backend.validation.StrongPassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Body của POST /api/admin/users (Admin tạo tài khoản). */
public record CreateUserRequest(
        @NotBlank(message = "Tên đăng nhập không được để trống")
        @Size(min = 3, max = 50, message = "Tên đăng nhập từ 3 đến 50 ký tự")
        @Pattern(regexp = "^[a-zA-Z0-9._]*$", message = "Tên đăng nhập chỉ gồm chữ không dấu, số, dấu chấm và gạch dưới")
        String username,

        @StrongPassword
        String password,

        @Size(max = 100, message = "Họ tên tối đa 100 ký tự")
        String fullName,

        @Email(message = "Email không hợp lệ")
        String email,

        Role role,
        Long apartmentId
) {}
