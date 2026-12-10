package com.bluemoon.backend.dto.vehicle;

import com.bluemoon.backend.enums.VehicleType;
import com.bluemoon.backend.validation.LicensePlate;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Thêm xe gửi. */
public record VehicleCreateRequest(
        @NotNull(message = "Phải chọn căn hộ cho xe")
        Long apartmentId,

        @NotBlank(message = "Biển số xe không được để trống")
        @LicensePlate
        String licensePlate,

        @NotNull(message = "Phải chọn loại xe")
        VehicleType vehicleType,

        @Size(max = 50, message = "Hãng / mẫu xe tối đa 50 ký tự")
        String brand,

        Boolean active
) {}
