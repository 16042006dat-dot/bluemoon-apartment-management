package com.bluemoon.backend.repository;

import com.bluemoon.backend.entity.Payment;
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

    List<Payment> findByStatus(String status);

    /** Kiểm tra phiếu thu đã tồn tại chưa (tránh tạo trùng khi generate-all). */
    boolean existsByApartmentIdAndFeeTypeIdAndFeePeriodId(Long apartmentId, Long feeTypeId, Long feePeriodId);

    long countByStatus(String status);

    // ---------------- Thống kê (periodId = null nghĩa là tất cả đợt thu) ----------------

    @Query("SELECT COUNT(p) FROM Payment p " +
            "WHERE p.status = :status AND (:periodId IS NULL OR p.feePeriod.id = :periodId)")
    long countByStatusInPeriod(@Param("status") String status, @Param("periodId") Long periodId);

    /** Tổng tiền thực thu. */
    @Query("SELECT COALESCE(SUM(p.amountPaid), 0) FROM Payment p " +
            "WHERE p.status = 'PAID' AND (:periodId IS NULL OR p.feePeriod.id = :periodId)")
    BigDecimal sumAmountPaid(@Param("periodId") Long periodId);

    /** Tổng tiền phải thu. */
    @Query("SELECT COALESCE(SUM(p.amountDue), 0) FROM Payment p " +
            "WHERE (:periodId IS NULL OR p.feePeriod.id = :periodId)")
    BigDecimal sumAmountDue(@Param("periodId") Long periodId);

    /** Tổng tiền còn nợ (phiếu chưa đóng). */
    @Query("SELECT COALESCE(SUM(p.amountDue), 0) FROM Payment p " +
            "WHERE p.status = 'UNPAID' AND (:periodId IS NULL OR p.feePeriod.id = :periodId)")
    BigDecimal sumAmountUnpaid(@Param("periodId") Long periodId);

    /** Số hộ còn ít nhất 1 phiếu chưa đóng. */
    @Query("SELECT COUNT(DISTINCT p.apartment.id) FROM Payment p " +
            "WHERE p.status = 'UNPAID' AND (:periodId IS NULL OR p.feePeriod.id = :periodId)")
    long countUnpaidApartments(@Param("periodId") Long periodId);
}
