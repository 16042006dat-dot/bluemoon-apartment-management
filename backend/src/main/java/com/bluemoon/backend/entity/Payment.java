package com.bluemoon.backend.entity;

import jakarta.persistence.*;
import com.bluemoon.backend.enums.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Phiếu thu: mỗi căn hộ - mỗi loại phí - mỗi đợt thu có đúng 1 phiếu.
 */
@Entity
@Table(
        name = "payments",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_payments_apartment_fee_period",
                columnNames = {"apartment_id", "fee_type_id", "fee_period_id"}
        )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "apartment_id", nullable = false)
    private Apartment apartment;

    @ManyToOne(optional = false)
    @JoinColumn(name = "fee_type_id", nullable = false)
    private FeeType feeType;

    @ManyToOne(optional = false)
    @JoinColumn(name = "fee_period_id", nullable = false)
    private FeePeriod feePeriod;

    /** Số tiền phải nộp (Diện tích x Đơn giá). */
    @Column(name = "amount_due", nullable = false, precision = 15, scale = 2)
    private BigDecimal amountDue = BigDecimal.ZERO;

    /** Số tiền thực nộp (có thể thiếu/thừa với khoản tự nguyện). */
    @Column(name = "amount_paid", nullable = false, precision = 15, scale = 2)
    private BigDecimal amountPaid = BigDecimal.ZERO;

    /** Trạng thái phiếu thu: UNPAID / PAID. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status = PaymentStatus.UNPAID;

    /** Ngày nộp. */
    @Column(name = "payment_date")
    private LocalDateTime paymentDate;

    /** Người thu. */
    @Column(name = "collected_by", length = 100)
    private String collectedBy;

    @Column(length = 255)
    private String note;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
