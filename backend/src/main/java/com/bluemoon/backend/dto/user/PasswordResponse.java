package com.bluemoon.backend.dto.user;

/** Mật khẩu hiện tại của 1 tài khoản, chỉ trả khi Admin bấm xem đúng tài khoản đó. */
public record PasswordResponse(String password) {}
