package com.bluemoon.backend.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Trạng thái hóa đơn. */
@Getter
@RequiredArgsConstructor
public enum BillStatus {
    UNPAID("Chưa đóng"),
    PARTIAL("Đóng một phần"),
    PAID("Đã đóng");

    private final String label;
}
