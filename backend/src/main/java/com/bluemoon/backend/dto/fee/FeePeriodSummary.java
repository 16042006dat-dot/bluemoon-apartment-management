package com.bluemoon.backend.dto.fee;

import com.bluemoon.backend.enums.CalculationMethod;
import com.bluemoon.backend.enums.FeePeriodStatus;
import com.bluemoon.backend.enums.VehicleType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Một dòng trong danh sách đợt thu, kèm tiến độ thu tiền. */
public record FeePeriodSummary(
        Long id,
        String name,
        Long feeTypeId,
        String feeTypeName,
        CalculationMethod calculationMethod,
        VehicleType vehicleType,
        BigDecimal unitPrice,
        LocalDate startDate,
        LocalDate endDate,
        FeePeriodStatus status,
        long billCount,
        long paidCount,
        BigDecimal totalDue,
        BigDecimal totalCollected,
        LocalDateTime deletedAt,
        String deletedByName
) {}
