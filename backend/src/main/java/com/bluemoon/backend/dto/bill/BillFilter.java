package com.bluemoon.backend.dto.bill;

import com.bluemoon.backend.enums.BillStatus;

public record BillFilter(Long feePeriodId, Long apartmentId, BillStatus status) {}
