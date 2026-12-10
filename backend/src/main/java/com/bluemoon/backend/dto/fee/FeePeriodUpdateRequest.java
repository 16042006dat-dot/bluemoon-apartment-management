package com.bluemoon.backend.dto.fee;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

/** Sửa đợt thu. Loại phí và đơn giá không đổi được vì hóa đơn đã tính theo chúng. */
public record FeePeriodUpdateRequest(
        @NotBlank(message = "Tên đợt thu không được để trống")
        @Size(max = 100, message = "Tên đợt thu tối đa 100 ký tự")
        String name,

        @NotNull(message = "Phải chọn ngày bắt đầu")
        LocalDate startDate,

        @NotNull(message = "Phải chọn ngày kết thúc")
        LocalDate endDate,

        @Size(max = 255, message = "Mô tả tối đa 255 ký tự")
        String description
) {}
