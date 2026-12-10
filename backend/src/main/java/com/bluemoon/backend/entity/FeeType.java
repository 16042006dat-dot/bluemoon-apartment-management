package com.bluemoon.backend.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import com.bluemoon.backend.enums.CalculationMethod;
import com.bluemoon.backend.enums.VehicleType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Loại phí: Phí dịch vụ, Phí quản lý, Quỹ từ thiện...
 */
@Entity
@Table(name = "fee_types")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class FeeType {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(length = 255)
    private String description;

    /** Đơn giá (VD: đồng/m2 với PER_M2, hoặc đồng/hộ với FIXED). */
    @Column(name = "unit_price", nullable = false, precision = 15, scale = 2)
    private BigDecimal unitPrice = BigDecimal.ZERO;

    /** Cách tính tiền: PER_M2 / FIXED / VOLUNTARY. */
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "calculation_method", nullable = false, length = 20)
    private CalculationMethod calculationMethod = CalculationMethod.PER_M2;

    /** Chỉ dùng với FIXED: phí gửi loại xe này, tiền = số xe đang gửi x đơn giá. null = không phải phí gửi xe. */
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "vehicle_type", length = 20)
    private VehicleType vehicleType;

    /** false = khoản đóng góp tự nguyện. */
    @Column(name = "is_mandatory", nullable = false)
    private Boolean mandatory = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
