package com.bluemoon.backend.enums;

/** Tình trạng cư trú của căn hộ. */
public enum ApartmentStatus {
    EMPTY("Trống"),
    OCCUPIED("Đang ở");

    private final String label;

    ApartmentStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
