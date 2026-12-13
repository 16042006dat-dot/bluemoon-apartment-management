package com.bluemoon.backend.dto.bill;

import com.bluemoon.backend.enums.BillStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** quantity, amountDue là null với khoản tự nguyện. */
public record BillSummary(
        Long id,
        Long apartmentId,
        String apartmentCode,
        String ownerName,
        Long feePeriodId,
        String feePeriodName,
        String feeTypeName,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal amountDue,
        BigDecimal amountPaid,
        BigDecimal remaining,
        BillStatus status,
        String note,
        String paymentProofUrl,
        LocalDateTime paymentProofUploadedAt,
        LocalDateTime deletedAt,
        String deletedByName
) {}
