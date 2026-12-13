package com.bluemoon.backend.repository;

import com.bluemoon.backend.entity.Vehicle;
import com.bluemoon.backend.enums.VehicleType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    boolean existsByLicensePlateAndDeletedAtIsNull(String licensePlate);

    Optional<Vehicle> findByIdAndDeletedAtIsNull(Long id);

    /** Tính cả xe đã xóa mềm (dòng vẫn còn trong DB). */
    boolean existsByApartmentId(Long apartmentId);

    long countByActiveTrueAndDeletedAtIsNull();

    @Query("SELECT v FROM Vehicle v JOIN FETCH v.apartment a WHERE v.deletedAt IS NULL AND (:apartmentId IS NULL OR a.id = :apartmentId) "
            + "AND (:type IS NULL OR v.vehicleType = :type) AND (:active IS NULL OR v.active = :active) "
            + "ORDER BY a.apartmentCode, v.licensePlate")
    List<Vehicle> search(@Param("apartmentId") Long apartmentId, @Param("type") VehicleType type,
                         @Param("active") Boolean active);

    @Query("SELECT v FROM Vehicle v JOIN FETCH v.apartment a LEFT JOIN FETCH v.deletedBy WHERE v.deletedAt IS NOT NULL "
            + "AND (:apartmentId IS NULL OR a.id = :apartmentId) ORDER BY v.deletedAt DESC, v.licensePlate")
    List<Vehicle> findDeleted(@Param("apartmentId") Long apartmentId);

    /** Xe đang gửi của 1 loại, bỏ qua xe đã được tính trên hóa đơn khác trong cùng kỳ (coveringBill). */
    String BILLABLE = "v.deletedAt IS NULL AND v.active = TRUE AND v.vehicleType = :type AND NOT EXISTS (SELECT b.id FROM Bill b "
            + "WHERE b.id = v.coveringBill.id AND b.deletedAt IS NULL AND b.feePeriod.startDate <= :end AND b.feePeriod.endDate >= :start)";

    /** Số xe phải tính phí trong kỳ start - end, gom theo căn hộ. */
    @Query("SELECT v.apartment.id AS apartmentId, COUNT(v) AS total FROM Vehicle v WHERE " + BILLABLE + " GROUP BY v.apartment.id")
    List<ApartmentVehicleCount> countBillableByApartment(@Param("type") VehicleType type,
                                                         @Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT COUNT(v) FROM Vehicle v WHERE v.apartment.id = :apartmentId AND " + BILLABLE)
    long countBillable(@Param("apartmentId") Long apartmentId, @Param("type") VehicleType type,
                       @Param("start") LocalDate start, @Param("end") LocalDate end);

    List<Vehicle> findByCoveringBillIdAndActiveTrueAndDeletedAtIsNull(Long billId);

    /** Mọi xe đang trỏ tới hóa đơn, kể cả xe đã xóa / ngừng gửi. */
    List<Vehicle> findByCoveringBillIdIn(Collection<Long> billIds);

    interface ApartmentVehicleCount {
        Long getApartmentId();

        Long getTotal();
    }
}
