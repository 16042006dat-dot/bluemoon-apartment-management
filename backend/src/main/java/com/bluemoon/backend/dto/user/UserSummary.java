package com.bluemoon.backend.dto.user;

import com.bluemoon.backend.enums.Role;

/** Thông tin tài khoản trả cho Frontend. Không bao giờ chứa mật khẩu. */
public record UserSummary(
        Long id,
        String username,
        String fullName,
        String email,
        String idCard,
        String gender,
        String avatarUrl,
        Role role,
        Long apartmentId,
        String apartmentCode,
        boolean enabled
) {}
