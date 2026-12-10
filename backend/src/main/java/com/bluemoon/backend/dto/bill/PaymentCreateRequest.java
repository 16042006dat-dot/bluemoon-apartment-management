package com.bluemoon.backend.dto.bill;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Xác nhận thu tiền. Người thu là tài khoản đang đăng nhập; paymentDate để trống thì lấy hôm nay. */
public record PaymentCreateRequest(
        @NotNull(message = "Nhập số tiền thực nộp")
        @Positive(message = "Số tiền thực nộp phải lớn hơn 0")
        @Digits(integer = 13, fraction = 2, message = "Số tiền không hợp lệ")
        BigDecimal amountPaid,

        @PastOrPresent(message = "Ngày nộp không được sau hôm nay")
        LocalDate paymentDate,

        @Size(max = 255, message = "Ghi chú tối đa 255 ký tự")
        String note
) {}
