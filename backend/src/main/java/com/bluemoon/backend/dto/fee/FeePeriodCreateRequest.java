package com.bluemoon.backend.dto.fee;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Tạo đợt thu. unitPrice để trống thì lấy đơn giá của loại phí. */
public record FeePeriodCreateRequest(
        @NotNull(message = "Phải chọn loại phí")
        Long feeTypeId,

        @NotBlank(message = "Tên đợt thu không được để trống")
        @Size(max = 100, message = "Tên đợt thu tối đa 100 ký tự")
        String name,

        @PositiveOrZero(message = "Đơn giá không được âm")
        @Digits(integer = 13, fraction = 2, message = "Đơn giá không hợp lệ")
        BigDecimal unitPrice,

        @NotNull(message = "Phải chọn ngày bắt đầu")
        LocalDate startDate,

        @NotNull(message = "Phải chọn ngày kết thúc")
        LocalDate endDate,

        @Size(max = 255, message = "Mô tả tối đa 255 ký tự")
        String description
) {}
