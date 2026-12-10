package com.bluemoon.backend.dto.user;

import com.bluemoon.backend.enums.Role;

/** Điều kiện lọc trên URL; keyword tìm theo tên đăng nhập, họ tên, email hoặc mã căn hộ. */
public record UserFilter(Role role, Boolean enabled, String keyword) {}
