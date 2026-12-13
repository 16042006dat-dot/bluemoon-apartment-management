package com.bluemoon.backend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Yêu cầu chỉnh sửa thông tin / phản ánh của cư dân gửi Ban quản trị (US13).
 */
@Entity
@Table(name = "feedbacks")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Feedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "apartment_id", nullable = false)
    private Apartment apartment;

    @Column(nullable = false, length = 50)
    private String username;

    /** RESIDENT_INFO / BILLING / VEHICLE / OTHER. */
    @Column(nullable = false, length = 30)
    private String category = "RESIDENT_INFO";

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 1000)
    private String content;

    /** PENDING / RESOLVED. */
    @Column(nullable = false, length = 20)
    private String status = "PENDING";

    @Column(name = "admin_reply", length = 500)
    private String adminReply;

    @Column(name = "resolved_by", length = 50)
    private String resolvedBy;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) { // dữ liệu mẫu có thể đặt sẵn thời điểm trong quá khứ
            createdAt = LocalDateTime.now();
        }
    }
}
