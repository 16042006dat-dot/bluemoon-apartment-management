package com.bluemoon.backend.service;

import com.bluemoon.backend.entity.Apartment;
import com.bluemoon.backend.entity.FeeType;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Công thức tính tiền hóa đơn:
 * PER_M2    = diện tích x đơn giá
 * FIXED     = 1 hộ x đơn giá; phí gửi xe (có vehicleType) = số xe đang gửi x đơn giá
 * UTILITY   = thu hộ theo thông báo từng hộ (Điện, Nước, Internet), số tiền nhập riêng từng căn
 * VOLUNTARY = để trống, hộ dân tự quyết số tiền
 */
@Component
public class FeeCalculator {

    /** Số lượng và số tiền phải nộp (đều null với khoản tự nguyện). */
    public record Result(BigDecimal quantity, BigDecimal amountDue) {}

    public Result calculate(Apartment apartment, FeeType feeType, BigDecimal unitPrice, long vehicleCount) {
        return switch (feeType.getCalculationMethod()) {
            case PER_M2 -> multiply(apartment.getArea(), unitPrice);
            case FIXED -> multiply(
                    feeType.getVehicleType() == null ? BigDecimal.ONE : BigDecimal.valueOf(vehicleCount),
                    unitPrice);
            case UTILITY -> new Result(
                    BigDecimal.ONE,
                    unitPrice != null && unitPrice.signum() > 0 ? unitPrice.setScale(2, RoundingMode.HALF_UP) : null);
            case VOLUNTARY -> new Result(null, null);
        };
    }

    private static Result multiply(BigDecimal quantity, BigDecimal unitPrice) {
        return new Result(quantity, quantity.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP));
    }
}
