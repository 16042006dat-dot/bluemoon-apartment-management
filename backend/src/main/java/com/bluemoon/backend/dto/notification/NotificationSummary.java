package com.bluemoon.backend.dto.notification;

import java.time.LocalDateTime;

/** Dữ liệu thông báo hiển thị trên chuông thông báo của cư dân. */
public record NotificationSummary(
        Long id,
        String title,
        String message,
        boolean read,
        LocalDateTime createdAt
) {}
