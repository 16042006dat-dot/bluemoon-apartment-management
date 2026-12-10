package com.bluemoon.backend.entity;

import com.bluemoon.backend.enums.BillStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Hóa đơn: mỗi căn hộ có tối đa 1 hóa đơn trong mỗi đợt thu. */
@Entity
@Table(
        name = "bills",
        uniqueConstraints = @UniqueConstraint(name = "uk_bills_apartment_period", columnNames = {"apartment_id", "fee_period_id"})
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Bill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "apartment_id", nullable = false)
    private Apartment apartment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fee_period_id", nullable = false)
    private FeePeriod feePeriod;

    /** Số lượng đã nhân với đơn giá: số m2, số xe hoặc 1 hộ. null = khoản tự nguyện. */
    @Column(precision = 10, scale = 2)
    private BigDecimal quantity;

    /** Số tiền phải nộp. null = khoản tự nguyện, hộ dân tự quyết số tiền. */
    @Column(name = "amount_due", precision = 15, scale = 2)
    private BigDecimal amountDue;

    /** Tổng số tiền đã nộp qua các lần thanh toán. */
    @Column(name = "amount_paid", nullable = false, precision = 15, scale = 2)
    private BigDecimal amountPaid = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private BillStatus status = BillStatus.UNPAID;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    /** Số tiền còn thiếu (khoản tự nguyện luôn là 0). */
    public BigDecimal getRemaining() {
        return amountDue == null ? BigDecimal.ZERO : amountDue.subtract(amountPaid).max(BigDecimal.ZERO);
    }
}
