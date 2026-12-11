package com.bluemoon.backend.dto.feedback;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Ban quản trị phản hồi & đánh dấu đã xử lý phản ánh cư dân. */
public record FeedbackResolveRequest(
        @NotBlank(message = "Vui lòng nhập nội dung phản hồi cho cư dân")
        @Size(max = 500, message = "Nội dung phản hồi tối đa 500 ký tự")
        String adminReply
) {}
