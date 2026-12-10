package com.bluemoon.backend.repository;

import com.bluemoon.backend.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    @Query("SELECT p FROM Payment p JOIN FETCH p.collector WHERE p.bill.id = :billId ORDER BY p.paymentDate, p.id")
    List<Payment> findByBill(@Param("billId") Long billId);

    boolean existsByBillFeePeriodId(Long feePeriodId);

    /** Lịch sử nộp tiền để xuất Excel (periodId = null: tất cả đợt thu). */
    @Query("SELECT p FROM Payment p JOIN FETCH p.collector JOIN FETCH p.bill b JOIN FETCH b.apartment "
            + "JOIN FETCH b.feePeriod fp JOIN FETCH fp.feeType "
            + "WHERE (:periodId IS NULL OR fp.id = :periodId) ORDER BY p.paymentDate, p.id")
    List<Payment> findForReport(@Param("periodId") Long periodId);
}
