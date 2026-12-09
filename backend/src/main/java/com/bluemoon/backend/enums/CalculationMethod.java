package com.bluemoon.backend.enums;

/** Cách tính tiền của một loại phí. */
public enum CalculationMethod {
    /** Tiền = Diện tích x Đơn giá. */
    PER_M2("Theo m²"),
    /** Tiền = Đơn giá (mỗi hộ như nhau). */
    FIXED("Cố định mỗi hộ"),
    /** Khoản tự nguyện: hộ dân tự quyết số tiền khi nộp. */
    VOLUNTARY("Tự nguyện");

    private final String label;

    CalculationMethod(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
