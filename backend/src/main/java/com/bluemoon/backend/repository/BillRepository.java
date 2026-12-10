package com.bluemoon.backend.repository;

import com.bluemoon.backend.entity.Bill;
import com.bluemoon.backend.enums.BillStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface BillRepository extends JpaRepository<Bill, Long> {

    boolean existsByApartmentId(Long apartmentId);

    /** Khóa dòng hóa đơn khi thu tiền để 2 người thu cùng lúc không ghi đè nhau. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Bill b WHERE b.id = :id")
    Optional<Bill> findForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Bill b WHERE b.feePeriod.id = :periodId AND b.apartment.id = :apartmentId")
    Optional<Bill> findForUpdate(@Param("periodId") Long periodId, @Param("apartmentId") Long apartmentId);

    @Query("SELECT b FROM Bill b JOIN FETCH b.apartment a JOIN FETCH b.feePeriod p JOIN FETCH p.feeType t "
            + "WHERE (:periodId IS NULL OR p.id = :periodId) AND (:apartmentId IS NULL OR a.id = :apartmentId) "
            + "AND (:status IS NULL OR b.status = :status) ORDER BY p.startDate DESC, p.id DESC, a.apartmentCode")
    List<Bill> search(@Param("periodId") Long periodId, @Param("apartmentId") Long apartmentId,
                      @Param("status") BillStatus status);

    @Query("SELECT b.apartment.id FROM Bill b WHERE b.feePeriod.id = :periodId")
    Set<Long> findApartmentIdsByPeriod(@Param("periodId") Long periodId);

    @Modifying
    @Query("DELETE FROM Bill b WHERE b.feePeriod.id = :periodId")
    void deleteByPeriod(@Param("periodId") Long periodId);

    /** Số hóa đơn và tổng tiền của từng đợt thu. */
    @Query("SELECT b.feePeriod.id AS feePeriodId, COUNT(b) AS billCount, "
            + "SUM(CASE WHEN b.status = com.bluemoon.backend.enums.BillStatus.PAID THEN 1 ELSE 0 END) AS paidCount, "
            + "COALESCE(SUM(b.amountDue), 0) AS totalDue, COALESCE(SUM(b.amountPaid), 0) AS totalCollected "
            + "FROM Bill b GROUP BY b.feePeriod.id")
    List<PeriodTotals> sumByPeriod();

    interface PeriodTotals {
        Long getFeePeriodId();

        long getBillCount();

        long getPaidCount();

        BigDecimal getTotalDue();

        BigDecimal getTotalCollected();
    }
}
