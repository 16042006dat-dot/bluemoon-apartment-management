package com.bluemoon.backend.service;

import com.bluemoon.backend.entity.Apartment;
import com.bluemoon.backend.entity.FeeType;
import com.bluemoon.backend.enums.CalculationMethod;
import com.bluemoon.backend.enums.VehicleType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class FeeCalculatorTest {

    private static FeeCalculator.Result calculate(CalculationMethod method, VehicleType vehicleType,
                                                  String unitPrice, long vehicles) {
        Apartment apartment = new Apartment();
        apartment.setArea(new BigDecimal("75.55"));
        FeeType feeType = new FeeType();
        feeType.setCalculationMethod(method);
        feeType.setVehicleType(vehicleType);
        return new FeeCalculator().calculate(apartment, feeType, new BigDecimal(unitPrice), vehicles);
    }

    @Test
    void perM2_isAreaTimesPrice() {
        assertEquals(new BigDecimal("528850.00"), calculate(CalculationMethod.PER_M2, null, "7000", 0).amountDue());
    }

    @Test
    void perM2_roundsHalfUp() {
        // 75.55 x 0.1 = 7.555 -> 7.56
        assertEquals(new BigDecimal("7.56"), calculate(CalculationMethod.PER_M2, null, "0.1", 0).amountDue());
    }

    @Test
    void fixed_isOnePerHousehold() {
        assertEquals(new BigDecimal("100000.00"), calculate(CalculationMethod.FIXED, null, "100000", 5).amountDue());
    }

    @Test
    void vehicleFee_isVehicleCountTimesPrice() {
        assertEquals(new BigDecimal("210000.00"),
                calculate(CalculationMethod.FIXED, VehicleType.MOTORBIKE, "70000", 3).amountDue());
        assertEquals(new BigDecimal("1200000.00"),
                calculate(CalculationMethod.FIXED, VehicleType.CAR, "1200000", 1).amountDue());
    }

    @Test
    void voluntary_hasNoAmount() {
        FeeCalculator.Result result = calculate(CalculationMethod.VOLUNTARY, null, "0", 0);
        assertNull(result.quantity());
        assertNull(result.amountDue());
    }
}
