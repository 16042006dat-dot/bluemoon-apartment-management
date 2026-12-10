package com.bluemoon.backend.dto.fee;

import com.bluemoon.backend.enums.CalculationMethod;
import com.bluemoon.backend.enums.VehicleType;
import java.math.BigDecimal;

public record FeeTypeSummary(
        Long id,
        String name,
        String description,
        CalculationMethod calculationMethod,
        VehicleType vehicleType,
        BigDecimal unitPrice,
        Boolean mandatory
) {}
