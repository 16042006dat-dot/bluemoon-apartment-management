package com.bluemoon.backend.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Loại xe gửi. Đơn giá gửi xe nằm ở bảng fee_types, không viết cứng ở đây. */
@Getter
@RequiredArgsConstructor
public enum VehicleType {
    MOTORBIKE("Xe máy"),
    CAR("Ô tô");

    private final String label;
}
