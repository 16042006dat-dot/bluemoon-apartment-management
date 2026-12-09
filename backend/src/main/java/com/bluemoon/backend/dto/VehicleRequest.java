package com.bluemoon.backend.dto;

import com.bluemoon.backend.enums.VehicleType;

/** Body thêm / sửa xe gửi. */
public record VehicleRequest(
        Long apartmentId,
        String licensePlate,
        VehicleType vehicleType,
        String brand,
        Boolean active
) {}
