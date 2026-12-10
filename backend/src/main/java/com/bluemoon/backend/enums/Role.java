package com.bluemoon.backend.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Vai trò tài khoản. */
@Getter
@RequiredArgsConstructor
public enum Role {
    /** Ban quản lý: toàn quyền với /api/admin/**. */
    ADMIN("Quản trị viên"),
    /** Kế toán: loại phí, đợt thu, thu tiền, thống kê. */
    ACCOUNTANT("Kế toán"),
    /** Cư dân: chỉ xem dữ liệu của căn hộ mình qua /api/user/**. */
    USER("Cư dân");

    private final String label;
}
