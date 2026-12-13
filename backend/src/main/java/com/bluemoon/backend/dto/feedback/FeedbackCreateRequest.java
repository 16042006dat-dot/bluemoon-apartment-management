package com.bluemoon.backend.dto.feedback;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Cư dân gửi yêu cầu báo sai thông tin / phản ánh (US13). */
public record FeedbackCreateRequest(
        @Size(max = 30, message = "Phân loại tối đa 30 ký tự")
        String category,

        @NotBlank(message = "Tiêu đề không được để trống")
        @Size(max = 150, message = "Tiêu đề tối đa 150 ký tự")
        String title,

        @NotBlank(message = "Nội dung chi tiết không được để trống")
        @Size(max = 1000, message = "Nội dung tối đa 1000 ký tự")
        String content
) {}
