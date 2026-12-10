package com.bluemoon.backend.entity;

import com.bluemoon.backend.enums.VehicleType;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Xe gửi của căn hộ (v2.0 - phí gửi xe).
 * Chỉ xe đang gửi (active = true) mới bị tính phí.
 */
@Entity
@Table(
        name = "vehicles",
        uniqueConstraints = @UniqueConstraint(name = "uk_vehicles_license_plate", columnNames = {"license_plate", "deleted_key"})
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Vehicle extends SoftDeletable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "apartment_id", nullable = false)
    private Apartment apartment;

    /** Biển số xe, viết hoa, không trùng (VD: 29A-123.45). */
    @Column(name = "license_plate", nullable = false, length = 20)
    private String licensePlate;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "vehicle_type", nullable = false, length = 20)
    private VehicleType vehicleType;

    /** Hãng / mẫu xe (không bắt buộc). */
    @Column(length = 50)
    private String brand;

    /** Đang gửi xe hay đã ngừng gửi. */
    @Column(nullable = false)
    private Boolean active = true;

    /**
     * Xe đổi loại sau khi đợt thu đã nộp tiền thì vẫn tính trên hóa đơn này đến hết đợt (xem VehicleBillingService).
     * null = tính trên hóa đơn của đúng loại xe như bình thường.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "covering_bill_id")
    private Bill coveringBill;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
