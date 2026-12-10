package com.bluemoon.backend.dto.fee;

import com.bluemoon.backend.enums.CalculationMethod;
import com.bluemoon.backend.enums.VehicleType;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** periodCount: số đợt thu đã tạo từ loại phí này. */
public record FeeTypeDetail(
        Long id,
        String name,
        String description,
        CalculationMethod calculationMethod,
        VehicleType vehicleType,
        BigDecimal unitPrice,
        Boolean mandatory,
        LocalDateTime createdAt,
        long periodCount
) {}
