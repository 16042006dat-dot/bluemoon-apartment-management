package com.bluemoon.backend.dto.vehicle;

import com.bluemoon.backend.enums.VehicleType;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record VehicleDetail(
        Long id,
        Long apartmentId,
        String apartmentCode,
        String ownerName,
        String licensePlate,
        VehicleType vehicleType,
        String brand,
        Boolean active,
        BigDecimal monthlyFee,
        LocalDateTime createdAt
) {}
