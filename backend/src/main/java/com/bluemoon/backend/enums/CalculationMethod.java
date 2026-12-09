package com.bluemoon.backend.enums;

/** Cách tính tiền của một loại phí. */
public enum CalculationMethod {
    /** Tiền = Diện tích x Đơn giá. */
    PER_M2("Theo m²"),
    /** Tiền = Đơn giá (mỗi hộ như nhau). */
    FIXED("Cố định mỗi hộ"),
    /** Khoản tự nguyện: hộ dân tự quyết số tiền khi nộp. */
    VOLUNTARY("Tự nguyện"),
    /** Phí gửi xe: tổng phí các xe đang gửi của căn hộ (70.000đ/xe máy, 1.200.000đ/ô tô), không dùng Đơn giá. */
    PER_VEHICLE("Theo số xe gửi");

    private final String label;

    CalculationMethod(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
