package com.bluemoon.backend.dto.resident;

import com.bluemoon.backend.enums.ResidentStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record ResidentDetail(
        Long id,
        Long apartmentId,
        String apartmentCode,
        String fullName,
        LocalDate dob,
        String idCard,
        String relation,
        ResidentStatus status,
        LocalDateTime createdAt
) {}
