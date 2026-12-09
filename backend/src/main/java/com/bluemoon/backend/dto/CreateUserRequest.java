package com.bluemoon.backend.dto;

import com.bluemoon.backend.enums.Role;

/** Body của POST /api/admin/users (Admin tạo tài khoản). */
public record CreateUserRequest(
        String username,
        String password,
        String fullName,
        String email,
        Role role,
        Long apartmentId
) {}
