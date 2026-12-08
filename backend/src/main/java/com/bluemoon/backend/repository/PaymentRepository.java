package com.bluemoon.backend.repository;

import com.bluemoon.backend.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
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

    /** Tổng tiền thực thu (dùng cho thống kê). */
    @Query("SELECT COALESCE(SUM(p.amountPaid), 0) FROM Payment p WHERE p.status = 'PAID'")
    BigDecimal sumAmountPaid();
}
