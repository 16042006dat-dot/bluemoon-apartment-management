package com.bluemoon.backend.dto.bill;

import com.bluemoon.backend.enums.BillStatus;

public record BillFilter(Long feePeriodId, Long apartmentId, BillStatus status, Boolean deleted) {

    /** deleted = true: chỉ lấy dữ liệu đã xóa mềm (để khôi phục). Mặc định chỉ lấy dữ liệu đang dùng. */
    public boolean onlyDeleted() {
        return Boolean.TRUE.equals(deleted);
    }
}
