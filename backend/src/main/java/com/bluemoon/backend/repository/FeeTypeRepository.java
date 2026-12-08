package com.bluemoon.backend.repository;

import com.bluemoon.backend.entity.FeeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface FeeTypeRepository extends JpaRepository<FeeType, Long> {

    Optional<FeeType> findByName(String name);

    boolean existsByName(String name);
}
