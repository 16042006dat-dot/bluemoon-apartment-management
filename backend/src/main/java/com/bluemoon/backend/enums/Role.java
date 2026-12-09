package com.bluemoon.backend.enums;

/** Vai trò tài khoản. */
public enum Role {
    /** Ban quản lý: toàn quyền với /api/admin/**. */
    ADMIN("Quản trị viên"),
    /** Cư dân: chỉ xem thông tin căn hộ và phiếu thu của mình qua /api/user/**. */
    USER("Cư dân");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
