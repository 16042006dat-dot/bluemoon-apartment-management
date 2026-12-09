package com.bluemoon.backend.dto;

import com.bluemoon.backend.enums.VehicleType;
import com.bluemoon.backend.validation.LicensePlate;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Body thêm / sửa xe gửi. */
public record VehicleRequest(
        @NotNull(message = "Phải chọn căn hộ cho xe")
        Long apartmentId,

        @NotBlank(message = "Biển số xe không được để trống")
        @LicensePlate
        String licensePlate,

        @NotNull(message = "Phải chọn loại xe (MOTORBIKE / CAR)")
        VehicleType vehicleType,

        @Size(max = 50, message = "Hãng / mẫu xe tối đa 50 ký tự")
        String brand,

        Boolean active
) {}
