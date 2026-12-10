package com.bluemoon.backend.dto.resident;

import com.bluemoon.backend.enums.ResidentStatus;

/** Điều kiện lọc trên URL; keyword tìm theo họ tên hoặc số CCCD. */
public record ResidentFilter(Long apartmentId, ResidentStatus status, String keyword) {}
