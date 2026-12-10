package com.bluemoon.backend.dto.apartment;

import com.bluemoon.backend.enums.ApartmentStatus;
import java.math.BigDecimal;

/** Một dòng trong danh sách căn hộ. */
public record ApartmentSummary(
        Long id,
        String apartmentCode,
        Integer floor,
        BigDecimal area,
        String ownerName,
        String phoneNumber,
        Integer numberOfMembers,
        ApartmentStatus status
) {}
