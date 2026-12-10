package com.bluemoon.backend.dto.fee;

import com.bluemoon.backend.enums.CalculationMethod;
import com.bluemoon.backend.enums.VehicleType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** Thêm loại phí. vehicleType chỉ dùng với FIXED: tiền = số xe loại đó x đơn giá. */
public record FeeTypeCreateRequest(
        @NotBlank(message = "Tên loại phí không được để trống")
        @Size(max = 100, message = "Tên loại phí tối đa 100 ký tự")
        String name,

        @Size(max = 255, message = "Mô tả tối đa 255 ký tự")
        String description,

        @NotNull(message = "Phải chọn cách tính")
        CalculationMethod calculationMethod,

        VehicleType vehicleType,

        @PositiveOrZero(message = "Đơn giá không được âm")
        @Digits(integer = 13, fraction = 2, message = "Đơn giá không hợp lệ")
        BigDecimal unitPrice
) {}
