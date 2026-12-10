package com.bluemoon.backend.dto.apartment;

import com.bluemoon.backend.enums.ApartmentStatus;

/** Điều kiện lọc trên URL; keyword tìm theo mã căn hộ hoặc tên chủ hộ. */
public record ApartmentFilter(Integer floor, ApartmentStatus status, String keyword) {}
