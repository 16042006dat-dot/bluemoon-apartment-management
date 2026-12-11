package com.bluemoon.backend.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Cách tính tiền của một loại phí. */
@Getter
@RequiredArgsConstructor
public enum CalculationMethod {
    /** Tiền = Diện tích x Đơn giá. */
    PER_M2("Theo m²"),
    /** Tiền = Đơn giá mỗi hộ. Nếu loại phí gắn với loại xe thì Tiền = Số xe đang gửi x Đơn giá. */
    FIXED("Cố định"),
    /** Thu hộ theo hóa đơn từng căn hộ (Điện, Nước, Internet). */
    UTILITY("Thu hộ (Điện/Nước/Internet)"),
    /** Khoản tự nguyện: hộ dân tự quyết số tiền khi nộp. */
    VOLUNTARY("Tự nguyện");

    private final String label;
}
