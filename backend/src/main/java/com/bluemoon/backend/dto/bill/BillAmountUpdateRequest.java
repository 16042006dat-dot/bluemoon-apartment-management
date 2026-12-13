package com.bluemoon.backend.dto.bill;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Dữ liệu cập nhật số lượng và số tiền phải nộp của từng hóa đơn (thu hộ Điện/Nước/Internet hoặc điều chỉnh). */
public record BillAmountUpdateRequest(
        @DecimalMin(value = "0", message = "Số lượng không được âm")
        BigDecimal quantity,

        @NotNull(message = "Nhập số tiền phải nộp")
        @DecimalMin(value = "0", message = "Số tiền phải nộp không được âm")
        BigDecimal amountDue,

        @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
        String note
) {}
