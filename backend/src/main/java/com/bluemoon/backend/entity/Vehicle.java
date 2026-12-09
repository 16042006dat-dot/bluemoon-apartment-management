package com.bluemoon.backend.entity;

import com.bluemoon.backend.enums.VehicleType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Xe gửi của căn hộ (v2.0 - phí gửi xe).
 * Chỉ xe đang gửi (active = true) mới bị tính phí.
 */
@Entity
@Table(name = "vehicles")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Vehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "apartment_id", nullable = false)
    private Apartment apartment;

    /** Biển số xe, viết hoa, không trùng (VD: 29A-123.45). */
    @Column(name = "license_plate", nullable = false, unique = true, length = 20)
    private String licensePlate;

    @Enumerated(EnumType.STRING)
    @Column(name = "vehicle_type", nullable = false, length = 20)
    private VehicleType vehicleType;

    /** Hãng / mẫu xe (không bắt buộc). */
    @Column(length = 50)
    private String brand;

    /** Đang gửi xe hay đã ngừng gửi. */
    @Column(nullable = false)
    private Boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    /** Phí gửi xe mỗi tháng (trả kèm trong JSON cho Frontend). */
    public BigDecimal getMonthlyFee() {
        return vehicleType == null ? BigDecimal.ZERO : vehicleType.getMonthlyFee();
    }
}
