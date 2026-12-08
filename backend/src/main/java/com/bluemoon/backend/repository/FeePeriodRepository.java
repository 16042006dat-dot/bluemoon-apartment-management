package com.bluemoon.backend.repository;

import com.bluemoon.backend.entity.FeePeriod;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FeePeriodRepository extends JpaRepository<FeePeriod, Long> {

    Optional<FeePeriod> findByName(String name);

    boolean existsByName(String name);

    List<FeePeriod> findAllByOrderByStartDateDesc();
}
