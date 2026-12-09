package com.bluemoon.backend.dto;

import com.bluemoon.backend.entity.User;
import com.bluemoon.backend.enums.Role;

/** Thông tin tài khoản trả cho Frontend (không có mật khẩu). */
public record UserResponse(
        Long id,
        String username,
        String fullName,
        String email,
        Role role,
        Long apartmentId,
        String apartmentCode,
        boolean enabled
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.getApartment() == null ? null : user.getApartment().getId(),
                user.getApartment() == null ? null : user.getApartment().getApartmentCode(),
                Boolean.TRUE.equals(user.getEnabled())
        );
    }
}
