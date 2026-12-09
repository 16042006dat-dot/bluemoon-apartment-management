package com.bluemoon.backend.repository;

import com.bluemoon.backend.entity.Resident;
import com.bluemoon.backend.enums.ResidentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ResidentRepository extends JpaRepository<Resident, Long> {

    List<Resident> findAllByOrderByApartmentApartmentCodeAscIdAsc();

    List<Resident> findByApartmentIdOrderByIdAsc(Long apartmentId);

    List<Resident> findByStatusOrderByApartmentApartmentCodeAsc(ResidentStatus status);

    boolean existsByApartmentId(Long apartmentId);
}
