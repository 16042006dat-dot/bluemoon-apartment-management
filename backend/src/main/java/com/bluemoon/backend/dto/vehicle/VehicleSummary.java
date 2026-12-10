package com.bluemoon.backend.dto.vehicle;

import com.bluemoon.backend.enums.VehicleType;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** monthlyFee: đơn giá hiện tại của loại phí gửi xe tương ứng. */
public record VehicleSummary(
        Long id,
        Long apartmentId,
        String apartmentCode,
        String licensePlate,
        VehicleType vehicleType,
        String brand,
        Boolean active,
        BigDecimal monthlyFee,
        LocalDateTime deletedAt,
        String deletedByName
) {}
