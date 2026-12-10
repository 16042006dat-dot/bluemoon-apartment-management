package com.bluemoon.backend.dto.vehicle;

import com.bluemoon.backend.enums.VehicleType;

public record VehicleFilter(Long apartmentId, VehicleType vehicleType, Boolean active) {}
