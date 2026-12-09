package com.bluemoon.backend.dto;

/**
 * Body của POST /api/auth/register (cư dân tự đăng ký).
 * otp: mã 6 số được gửi tới email; apartmentCode: mã căn hộ đang ở (vd A1203).
 */
public record RegisterRequest(
        String username,
        String password,
        String fullName,
        String email,
        String otp,
        String apartmentCode
) {}
