package com.bluemoon.backend.dto.apartment;

import com.bluemoon.backend.dto.resident.ResidentSummary;
import com.bluemoon.backend.enums.ApartmentStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Chi tiết căn hộ kèm danh sách nhân khẩu. */
public record ApartmentDetail(
        Long id,
        String apartmentCode,
        Integer floor,
        BigDecimal area,
        String ownerName,
        String phoneNumber,
        Integer numberOfMembers,
        ApartmentStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        List<ResidentSummary> residents
) {}
