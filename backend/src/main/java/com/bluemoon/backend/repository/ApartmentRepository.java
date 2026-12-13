package com.bluemoon.backend.repository;

import com.bluemoon.backend.entity.Apartment;
import com.bluemoon.backend.enums.ApartmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ApartmentRepository extends JpaRepository<Apartment, Long> {

    Optional<Apartment> findByApartmentCode(String apartmentCode);

    boolean existsByApartmentCode(String apartmentCode);

    long countByStatus(ApartmentStatus status);

    @Query("SELECT a FROM Apartment a WHERE (:floor IS NULL OR a.floor = :floor) "
            + "AND (:status IS NULL OR a.status = :status) "
            + "AND (:keyword IS NULL OR LOWER(a.apartmentCode) LIKE :keyword OR LOWER(a.ownerName) LIKE :keyword) "
            + "ORDER BY a.apartmentCode")
    List<Apartment> search(@Param("floor") Integer floor, @Param("status") ApartmentStatus status,
                           @Param("keyword") String keyword);
}
