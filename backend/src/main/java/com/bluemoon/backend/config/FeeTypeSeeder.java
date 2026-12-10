package com.bluemoon.backend.config;

import com.bluemoon.backend.entity.FeeType;
import com.bluemoon.backend.enums.CalculationMethod;
import com.bluemoon.backend.enums.VehicleType;
import com.bluemoon.backend.repository.FeeTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;

/**
 * Thêm sẵn 2 loại phí gửi xe vào bảng fee_types nếu chưa có.
 * Admin đổi đơn giá ở trang Loại phí; khởi động lại không ghi đè.
 */
@Component
@Order(2)
@RequiredArgsConstructor
public class FeeTypeSeeder implements CommandLineRunner {

    private final FeeTypeRepository feeTypeRepository;

    @Override
    public void run(String... args) {
        seed("Phí gửi xe máy", VehicleType.MOTORBIKE, new BigDecimal("70000"));
        seed("Phí gửi ô tô", VehicleType.CAR, new BigDecimal("1200000"));
    }

    private void seed(String name, VehicleType vehicleType, BigDecimal unitPrice) {
        if (feeTypeRepository.findFirstByVehicleTypeOrderByIdAsc(vehicleType).isPresent()
                || feeTypeRepository.existsByName(name)) {
            return;
        }
        FeeType feeType = new FeeType();
        feeType.setName(name);
        feeType.setDescription("Tiền = số xe đang gửi x đơn giá");
        feeType.setCalculationMethod(CalculationMethod.FIXED);
        feeType.setVehicleType(vehicleType);
        feeType.setUnitPrice(unitPrice);
        feeTypeRepository.save(feeType);
    }
}
