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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Hóa đơn: mỗi căn hộ có tối đa 1 hóa đơn trong mỗi đợt thu. */
@Entity
@Table(
        name = "bills",
        uniqueConstraints = @UniqueConstraint(name = "uk_bills_apartment_period", columnNames = {"apartment_id", "fee_period_id", "deleted_key"})
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Bill extends SoftDeletable {

    private static final int NOTE_LENGTH = 500;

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

    /** Lý do hóa đơn thay đổi: đổi xe, truy thu, hoàn tiền... Mỗi dòng 1 lần, mới nhất ở cuối. */
    @Column(length = NOTE_LENGTH)
    private String note;

    /** Ảnh chứng từ chuyển khoản do cư dân tải lên (data URL hoặc URL ảnh). */
    @Column(name = "payment_proof_url", columnDefinition = "MEDIUMTEXT")
    private String paymentProofUrl;

    /** Thời điểm cư dân tải lên ảnh chuyển khoản gần nhất. */
    @Column(name = "payment_proof_uploaded_at")
    private LocalDateTime paymentProofUploadedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    /** Thêm 1 dòng ghi chú kèm ngày; quá dài thì bỏ bớt dòng cũ nhất. */
    public void addNote(String text) {
        String line = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + ": " + text;
        String all = note == null ? line : note + "\n" + line;
        while (all.length() > NOTE_LENGTH && all.contains("\n")) {
            all = all.substring(all.indexOf('\n') + 1);
        }
        note = all;
    }

    /** Số tiền còn thiếu (khoản tự nguyện luôn là 0). */
    public BigDecimal getRemaining() {
        return amountDue == null ? BigDecimal.ZERO : amountDue.subtract(amountPaid).max(BigDecimal.ZERO);
    }
}
