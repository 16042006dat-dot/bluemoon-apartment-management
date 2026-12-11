package com.bluemoon.backend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Đợt thu của một loại phí, VD: "Tháng 12/2026" của "Phí dịch vụ". */
@Entity
@Table(
        name = "fee_periods",
        uniqueConstraints = @UniqueConstraint(name = "uk_fee_periods_type_name", columnNames = {"fee_type_id", "name", "deleted_key"})
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class FeePeriod extends SoftDeletable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fee_type_id", nullable = false)
    private FeeType feeType;

    @Column(nullable = false, length = 100)
    private String name;

    /** Đơn giá áp dụng cho đợt này; sửa đơn giá của loại phí không làm đổi đợt đã tạo. */
    @Column(name = "unit_price", nullable = false, precision = 15, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(length = 255)
    private String description;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
