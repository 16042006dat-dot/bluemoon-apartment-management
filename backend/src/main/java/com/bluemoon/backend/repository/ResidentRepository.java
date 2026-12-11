package com.bluemoon.backend.repository;

import com.bluemoon.backend.entity.Resident;
import com.bluemoon.backend.enums.ResidentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ResidentRepository extends JpaRepository<Resident, Long> {

    List<Resident> findByApartmentIdOrderByIdAsc(Long apartmentId);

    boolean existsByApartmentId(Long apartmentId);

    boolean existsByIdCard(String idCard);

    boolean existsByIdCardAndIdNot(String idCard, Long id);

    long countByStatus(ResidentStatus status);

    @Query("SELECT r FROM Resident r JOIN FETCH r.apartment a WHERE (:apartmentId IS NULL OR a.id = :apartmentId) "
            + "AND (:status IS NULL OR r.status = :status) "
            + "AND (:keyword IS NULL OR LOWER(r.fullName) LIKE :keyword OR r.idCard LIKE :keyword) "
            + "ORDER BY a.apartmentCode, r.id")
    List<Resident> search(@Param("apartmentId") Long apartmentId, @Param("status") ResidentStatus status,
                          @Param("keyword") String keyword);
}
