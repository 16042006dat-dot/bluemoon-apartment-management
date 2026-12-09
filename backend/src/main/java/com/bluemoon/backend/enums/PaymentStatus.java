package com.bluemoon.backend.enums;

/** Trạng thái phiếu thu. */
public enum PaymentStatus {
    UNPAID("Chưa đóng"),
    PAID("Đã đóng");

    private final String label;

    PaymentStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
