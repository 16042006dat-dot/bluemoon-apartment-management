package com.bluemoon.backend.dto.fee;

import com.bluemoon.backend.enums.FeePeriodStatus;

public record FeePeriodFilter(Long feeTypeId, FeePeriodStatus status) {}
