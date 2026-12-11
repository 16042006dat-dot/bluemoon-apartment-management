package com.bluemoon.backend.dto.feedback;

import com.bluemoon.backend.entity.Feedback;

import java.time.LocalDateTime;

public record FeedbackSummary(
        Long id,
        Long apartmentId,
        String apartmentCode,
        String username,
        String category,
        String title,
        String content,
        String status,
        String adminReply,
        String resolvedBy,
        LocalDateTime resolvedAt,
        LocalDateTime createdAt
) {
    public static FeedbackSummary from(Feedback f) {
        return new FeedbackSummary(
                f.getId(),
                f.getApartment().getId(),
                f.getApartment().getApartmentCode(),
                f.getUsername(),
                f.getCategory(),
                f.getTitle(),
                f.getContent(),
                f.getStatus(),
                f.getAdminReply(),
                f.getResolvedBy(),
                f.getResolvedAt(),
                f.getCreatedAt()
        );
    }
}
