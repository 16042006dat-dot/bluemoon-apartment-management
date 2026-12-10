package com.bluemoon.backend.dto.statistics;

import com.bluemoon.backend.entity.FeePeriod;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.YearMonth;

/** Điều kiện lọc thống kê, bỏ trống = tất cả. month (VD: 2026-12) là tháng bắt đầu của đợt thu. */
public record StatisticsFilter(
        Long feePeriodId,
        @DateTimeFormat(pattern = "yyyy-MM") YearMonth month,
        Long feeTypeId
) {
    public boolean matches(FeePeriod period) {
        return (month == null || month.equals(YearMonth.from(period.getStartDate())))
                && (feeTypeId == null || feeTypeId.equals(period.getFeeType().getId()));
    }
}
