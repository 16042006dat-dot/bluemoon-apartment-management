package com.bluemoon.backend.dto.apartment;

import com.bluemoon.backend.validation.ApartmentCode;
import com.bluemoon.backend.validation.PhoneNumber;
import com.bluemoon.backend.validation.UniqueApartmentCode;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** Thêm căn hộ. Chủ hộ, số nhân khẩu, trạng thái được tính từ danh sách nhân khẩu nên không nhập ở đây. */
public record ApartmentCreateRequest(
        @NotBlank(message = "Mã căn hộ không được để trống")
        @ApartmentCode
        @UniqueApartmentCode
        String apartmentCode,

        @NotNull(message = "Tầng không được để trống")
        @Min(value = 1, message = "Tầng phải >= 1")
        @Max(value = 100, message = "Tầng phải <= 100")
        Integer floor,

        @NotNull(message = "Diện tích không được để trống")
        @DecimalMin(value = "0", inclusive = false, message = "Diện tích phải lớn hơn 0")
        @DecimalMax(value = "1000", message = "Diện tích tối đa 1000 m²")
        BigDecimal area,

        @PhoneNumber
        String phoneNumber
) {}
