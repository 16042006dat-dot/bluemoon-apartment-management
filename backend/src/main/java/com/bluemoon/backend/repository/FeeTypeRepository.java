package com.bluemoon.backend.repository;

import com.bluemoon.backend.entity.FeeType;
import com.bluemoon.backend.enums.CalculationMethod;
import com.bluemoon.backend.enums.VehicleType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface FeeTypeRepository extends JpaRepository<FeeType, Long> {

    boolean existsByName(String name);

    /** Loại phí gửi của 1 loại xe (lấy loại phí tạo sớm nhất nếu có nhiều). */
    Optional<FeeType> findFirstByVehicleTypeOrderByIdAsc(VehicleType vehicleType);

    @Query("SELECT f FROM FeeType f WHERE (:method IS NULL OR f.calculationMethod = :method) "
            + "AND (:keyword IS NULL OR LOWER(f.name) LIKE :keyword) ORDER BY f.name")
    List<FeeType> search(@Param("method") CalculationMethod method, @Param("keyword") String keyword);
}
