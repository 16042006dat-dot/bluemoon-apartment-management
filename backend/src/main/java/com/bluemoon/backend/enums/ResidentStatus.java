package com.bluemoon.backend.enums;

/** Tình trạng cư trú của một nhân khẩu. */
public enum ResidentStatus {
    /** Thường trú. */
    RESIDENT("Thường trú"),
    /** Tạm vắng (vẫn thuộc hộ nhưng đang đi vắng). */
    TEMP_AWAY("Tạm vắng"),
    /** Tạm trú (người ở nơi khác đến ở tạm). */
    TEMP_RESIDENT("Tạm trú");

    private final String label;

    ResidentStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
