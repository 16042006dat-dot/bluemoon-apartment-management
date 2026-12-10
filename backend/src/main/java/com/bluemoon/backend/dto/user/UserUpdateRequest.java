package com.bluemoon.backend.dto.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/** Admin sửa thông tin tài khoản (không đổi tên đăng nhập, vai trò; mật khẩu có API riêng). */
public record UserUpdateRequest(
        @Size(max = 100, message = "Họ tên tối đa 100 ký tự")
        String fullName,

        @Email(message = "Email không hợp lệ")
        @Size(max = 100, message = "Email tối đa 100 ký tự")
        String email,

        Long apartmentId
) {}
