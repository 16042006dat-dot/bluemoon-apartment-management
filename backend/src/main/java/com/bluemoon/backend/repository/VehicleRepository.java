package com.bluemoon.backend.repository;

import com.bluemoon.backend.entity.Vehicle;
import com.bluemoon.backend.enums.VehicleType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    boolean existsByLicensePlate(String licensePlate);

    boolean existsByApartmentId(Long apartmentId);

    long countByActiveTrue();

    @Query("SELECT v FROM Vehicle v JOIN FETCH v.apartment a WHERE (:apartmentId IS NULL OR a.id = :apartmentId) "
            + "AND (:type IS NULL OR v.vehicleType = :type) AND (:active IS NULL OR v.active = :active) "
            + "ORDER BY a.apartmentCode, v.licensePlate")
    List<Vehicle> search(@Param("apartmentId") Long apartmentId, @Param("type") VehicleType type,
                         @Param("active") Boolean active);

    /** Số xe đang gửi của 1 loại xe, gom theo căn hộ. */
    @Query("SELECT v.apartment.id AS apartmentId, COUNT(v) AS total FROM Vehicle v "
            + "WHERE v.active = TRUE AND v.vehicleType = :type GROUP BY v.apartment.id")
    List<ApartmentVehicleCount> countActiveByApartment(@Param("type") VehicleType type);

    interface ApartmentVehicleCount {
        Long getApartmentId();

        Long getTotal();
    }
}
