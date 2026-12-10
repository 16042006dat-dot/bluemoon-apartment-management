package com.bluemoon.backend.dto.bill;

import java.time.LocalDateTime;
import java.util.List;

/** Hóa đơn kèm lịch sử thanh toán. */
public record BillDetail(BillSummary bill, LocalDateTime createdAt, List<PaymentSummary> payments) {}
