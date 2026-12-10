package com.bluemoon.backend.repository;

import com.bluemoon.backend.entity.FeePeriod;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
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
}
