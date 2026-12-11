package com.bluemoon.backend.dto.bill;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** Hoàn tiền / sửa khoản thu nhầm. Bắt buộc ghi lý do để đối chiếu về sau. */
public record PaymentRefundRequest(
        @NotNull(message = "Nhập số tiền hoàn")
        @Positive(message = "Số tiền hoàn phải lớn hơn 0")
        @Digits(integer = 13, fraction = 2, message = "Số tiền không hợp lệ")
        BigDecimal amount,

        @NotBlank(message = "Nhập lý do hoàn tiền")
        @Size(max = 200, message = "Lý do tối đa 200 ký tự")
        String reason
) {}
