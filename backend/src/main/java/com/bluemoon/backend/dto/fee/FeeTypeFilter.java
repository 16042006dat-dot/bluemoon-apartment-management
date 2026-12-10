package com.bluemoon.backend.dto.fee;

import com.bluemoon.backend.enums.CalculationMethod;

public record FeeTypeFilter(CalculationMethod calculationMethod, String keyword) {}
