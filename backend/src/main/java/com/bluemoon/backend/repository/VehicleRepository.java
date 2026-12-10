package com.bluemoon.backend.repository;

import com.bluemoon.backend.entity.Vehicle;
import com.bluemoon.backend.enums.VehicleType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    boolean existsByLicensePlate(String licensePlate);

    boolean existsByApartmentId(Long apartmentId);

    @Query("SELECT v FROM Vehicle v JOIN FETCH v.apartment a WHERE (:apartmentId IS NULL OR a.id = :apartmentId) "
            + "AND (:type IS NULL OR v.vehicleType = :type) AND (:active IS NULL OR v.active = :active) "
            + "ORDER BY a.apartmentCode, v.licensePlate")
    List<Vehicle> search(@Param("apartmentId") Long apartmentId, @Param("type") VehicleType type,
                         @Param("active") Boolean active);

    /** Xe đang gửi của 1 loại, bỏ qua xe đã được tính trên hóa đơn khác trong cùng kỳ (coveringBill). */
    String BILLABLE = "v.active = TRUE AND v.vehicleType = :type AND NOT EXISTS (SELECT b.id FROM Bill b "
            + "WHERE b.id = v.coveringBill.id AND b.feePeriod.startDate <= :end AND b.feePeriod.endDate >= :start)";

    /** Số xe phải tính phí trong kỳ start - end, gom theo căn hộ. */
    @Query("SELECT v.apartment.id AS apartmentId, COUNT(v) AS total FROM Vehicle v WHERE " + BILLABLE + " GROUP BY v.apartment.id")
    List<ApartmentVehicleCount> countBillableByApartment(@Param("type") VehicleType type,
                                                         @Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT COUNT(v) FROM Vehicle v WHERE v.apartment.id = :apartmentId AND " + BILLABLE)
    long countBillable(@Param("apartmentId") Long apartmentId, @Param("type") VehicleType type,
                       @Param("start") LocalDate start, @Param("end") LocalDate end);

    List<Vehicle> findByCoveringBillIdAndActiveTrue(Long billId);

    interface ApartmentVehicleCount {
        Long getApartmentId();

        Long getTotal();
    }
}
