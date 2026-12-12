package com.bluemoon.backend.dto.bill;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Dữ liệu cư dân tải lên ảnh chứng từ đã chuyển khoản cho một hóa đơn. */
public record BillProofUploadRequest(
        @NotBlank(message = "Vui lòng chọn ảnh đã chuyển khoản")
        @Size(max = 800_000, message = "Ảnh quá lớn, vui lòng chọn ảnh nhỏ hơn")
        String proofImageUrl,

        @Size(max = 250, message = "Ghi chú tối đa 250 ký tự")
        String note
) {}
