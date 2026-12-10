package com.bluemoon.backend.repository;

import com.bluemoon.backend.entity.FeePeriod;
import com.bluemoon.backend.enums.VehicleType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface FeePeriodRepository extends JpaRepository<FeePeriod, Long> {

    boolean existsByFeeTypeIdAndName(Long feeTypeId, String name);

    long countByFeeTypeId(Long feeTypeId);

    @Query("SELECT p FROM FeePeriod p JOIN FETCH p.feeType WHERE p.id = :id")
    Optional<FeePeriod> findWithFeeType(@Param("id") Long id);

    @Query("SELECT p FROM FeePeriod p JOIN FETCH p.feeType t WHERE (:feeTypeId IS NULL OR t.id = :feeTypeId) "
            + "ORDER BY p.startDate DESC, p.id DESC")
    List<FeePeriod> search(@Param("feeTypeId") Long feeTypeId);

    /** Các đợt thu phí gửi xe chưa kết thúc tính đến ngày from. */
    @Query("SELECT p FROM FeePeriod p JOIN FETCH p.feeType t WHERE t.vehicleType IS NOT NULL AND p.endDate >= :from ORDER BY p.startDate, p.id")
    List<FeePeriod> findVehiclePeriodsEndingFrom(@Param("from") LocalDate from);

    @Query("SELECT p FROM FeePeriod p WHERE p.feeType.vehicleType = :type AND p.startDate <= :end AND p.endDate >= :start ORDER BY p.startDate, p.id")
    List<FeePeriod> findOverlapping(@Param("type") VehicleType type, @Param("start") LocalDate start, @Param("end") LocalDate end);
}
