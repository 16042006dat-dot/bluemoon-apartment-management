package com.bluemoon.backend.dto.bill;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PaymentSummary(
        Long id,
        BigDecimal amountPaid,
        LocalDate paymentDate,
        String collectorName,
        String note
) {}
