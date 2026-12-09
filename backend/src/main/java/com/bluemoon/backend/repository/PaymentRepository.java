package com.bluemoon.backend.repository;

import com.bluemoon.backend.entity.Payment;
import com.bluemoon.backend.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findByFeePeriodId(Long feePeriodId);

    List<Payment> findByApartmentId(Long apartmentId);

    boolean existsByApartmentId(Long apartmentId);

    List<Payment> findByStatus(PaymentStatus status);

    /** Kiểm tra phiếu thu đã tồn tại chưa (tránh tạo trùng khi generate-all). */
    boolean existsByApartmentIdAndFeeTypeIdAndFeePeriodId(Long apartmentId, Long feeTypeId, Long feePeriodId);

    long countByStatus(PaymentStatus status);

    // ---------------- Thống kê (periodId = null nghĩa là tất cả đợt thu) ----------------

    @Query("SELECT COUNT(p) FROM Payment p " +
            "WHERE p.status = :status AND (:periodId IS NULL OR p.feePeriod.id = :periodId)")
    long countByStatusInPeriod(@Param("status") PaymentStatus status, @Param("periodId") Long periodId);

    /** Tổng tiền thực nộp của các phiếu có trạng thái status. */
    @Query("SELECT COALESCE(SUM(p.amountPaid), 0) FROM Payment p " +
            "WHERE p.status = :status AND (:periodId IS NULL OR p.feePeriod.id = :periodId)")
    BigDecimal sumAmountPaidByStatus(@Param("status") PaymentStatus status, @Param("periodId") Long periodId);

    /** Toàn bộ phiếu thu (kèm căn hộ, loại phí, đợt thu) để xuất Excel, sắp theo đợt -> căn hộ -> loại phí. */
    @Query("SELECT p FROM Payment p JOIN FETCH p.apartment a JOIN FETCH p.feeType f JOIN FETCH p.feePeriod fp " +
            "WHERE (:periodId IS NULL OR fp.id = :periodId) " +
            "ORDER BY fp.startDate DESC, a.apartmentCode ASC, f.name ASC")
    List<Payment> findForReport(@Param("periodId") Long periodId);

    /** Tổng tiền phải nộp của các phiếu có trạng thái status. */
    @Query("SELECT COALESCE(SUM(p.amountDue), 0) FROM Payment p " +
            "WHERE p.status = :status AND (:periodId IS NULL OR p.feePeriod.id = :periodId)")
    BigDecimal sumAmountDueByStatus(@Param("status") PaymentStatus status, @Param("periodId") Long periodId);

    /** Tổng tiền phải thu (mọi trạng thái). */
    @Query("SELECT COALESCE(SUM(p.amountDue), 0) FROM Payment p " +
            "WHERE (:periodId IS NULL OR p.feePeriod.id = :periodId)")
    BigDecimal sumAmountDue(@Param("periodId") Long periodId);

    /** Số hộ có ít nhất 1 phiếu ở trạng thái status. */
    @Query("SELECT COUNT(DISTINCT p.apartment.id) FROM Payment p " +
            "WHERE p.status = :status AND (:periodId IS NULL OR p.feePeriod.id = :periodId)")
    long countApartmentsByStatus(@Param("status") PaymentStatus status, @Param("periodId") Long periodId);
}
