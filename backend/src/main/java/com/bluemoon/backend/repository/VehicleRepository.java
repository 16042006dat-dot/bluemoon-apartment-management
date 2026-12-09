package com.bluemoon.backend.repository;

import com.bluemoon.backend.entity.Vehicle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    List<Vehicle> findAllByOrderByApartmentApartmentCodeAscLicensePlateAsc();

    List<Vehicle> findByApartmentIdOrderByLicensePlateAsc(Long apartmentId);

    List<Vehicle> findByApartmentIdAndActiveTrue(Long apartmentId);

    boolean existsByLicensePlate(String licensePlate);

    boolean existsByApartmentId(Long apartmentId);
}
