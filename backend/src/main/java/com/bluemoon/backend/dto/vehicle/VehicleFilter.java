package com.bluemoon.backend.dto.vehicle;

import com.bluemoon.backend.enums.VehicleType;

public record VehicleFilter(Long apartmentId, VehicleType vehicleType, Boolean active, Boolean deleted) {

    /** deleted = true: chỉ lấy dữ liệu đã xóa mềm (để khôi phục). Mặc định chỉ lấy dữ liệu đang dùng. */
    public boolean onlyDeleted() {
        return Boolean.TRUE.equals(deleted);
    }
}
