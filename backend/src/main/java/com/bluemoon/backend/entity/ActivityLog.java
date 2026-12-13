package com.bluemoon.backend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Nhật ký thao tác hệ thống / Audit Log (NFR-005).
 */
@Entity
@Table(name = "activity_logs", indexes = @Index(name = "idx_activity_logs_created_at", columnList = "created_at"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ActivityLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String username;

    /** CREATE / UPDATE / DELETE / PAY / GENERATE / CHANGE_PASSWORD / RESET_PASSWORD. */
    @Column(nullable = false, length = 50)
    private String action;

    /** APARTMENT / RESIDENT / PAYMENT / VEHICLE / USER / AUTH. */
    @Column(name = "target_type", nullable = false, length = 50)
    private String targetType;

    @Column(nullable = false, length = 255)
    private String description;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) { // dữ liệu mẫu có thể đặt sẵn thời điểm trong quá khứ
            createdAt = LocalDateTime.now();
        }
    }
}
