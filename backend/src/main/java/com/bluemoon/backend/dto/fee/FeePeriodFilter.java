package com.bluemoon.backend.dto.fee;

import com.bluemoon.backend.enums.FeePeriodStatus;

public record FeePeriodFilter(Long feeTypeId, FeePeriodStatus status, Boolean deleted) {

    /** deleted = true: chỉ lấy dữ liệu đã xóa mềm (để khôi phục). Mặc định chỉ lấy dữ liệu đang dùng. */
    public boolean onlyDeleted() {
        return Boolean.TRUE.equals(deleted);
    }
}
