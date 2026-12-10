package com.bluemoon.backend.dto.fee;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** Sửa loại phí. Đơn giá mới chỉ áp dụng cho đợt thu tạo sau đó; cách tính không đổi được. */
public record FeeTypeUpdateRequest(
        @NotBlank(message = "Tên loại phí không được để trống")
        @Size(max = 100, message = "Tên loại phí tối đa 100 ký tự")
        String name,

        @Size(max = 255, message = "Mô tả tối đa 255 ký tự")
        String description,

        @PositiveOrZero(message = "Đơn giá không được âm")
        @Digits(integer = 13, fraction = 2, message = "Đơn giá không hợp lệ")
        BigDecimal unitPrice
) {}
