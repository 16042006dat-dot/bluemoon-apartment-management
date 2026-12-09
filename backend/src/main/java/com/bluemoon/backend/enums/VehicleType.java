package com.bluemoon.backend.enums;

import java.math.BigDecimal;

/** Loại xe gửi trong chung cư và phí gửi xe mỗi tháng (v2.0). */
public enum VehicleType {
    MOTORBIKE("Xe máy", new BigDecimal("70000")),
    CAR("Ô tô", new BigDecimal("1200000"));

    private final String label;
    private final BigDecimal monthlyFee;

    VehicleType(String label, BigDecimal monthlyFee) {
        this.label = label;
        this.monthlyFee = monthlyFee;
    }

    public String getLabel() {
        return label;
    }

    public BigDecimal getMonthlyFee() {
        return monthlyFee;
    }
}
