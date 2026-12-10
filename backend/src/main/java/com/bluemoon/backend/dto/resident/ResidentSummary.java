package com.bluemoon.backend.dto.resident;

import com.bluemoon.backend.enums.ResidentStatus;
import java.time.LocalDate;

public record ResidentSummary(
        Long id,
        Long apartmentId,
        String apartmentCode,
        String fullName,
        LocalDate dob,
        String idCard,
        String relation,
        ResidentStatus status
) {}
