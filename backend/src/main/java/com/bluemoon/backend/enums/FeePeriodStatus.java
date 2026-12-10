package com.bluemoon.backend.enums;

import java.time.LocalDate;

/** Trạng thái đợt thu, tính theo ngày nên không lưu trong Database. */
public enum FeePeriodStatus {
    UPCOMING, OPEN, ENDED;

    public static FeePeriodStatus of(LocalDate start, LocalDate end, LocalDate today) {
        if (today.isBefore(start)) return UPCOMING;
        return today.isAfter(end) ? ENDED : OPEN;
    }
}
