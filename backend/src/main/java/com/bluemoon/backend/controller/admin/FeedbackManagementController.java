package com.bluemoon.backend.controller.admin;

import com.bluemoon.backend.dto.feedback.FeedbackResolveRequest;
import com.bluemoon.backend.dto.feedback.FeedbackSummary;
import com.bluemoon.backend.service.FeedbackService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** [ADMIN] API quản lý và phản hồi yêu cầu / báo sai thông tin của cư dân (US13). */
@RestController
@RequestMapping("/api/admin/feedbacks")
@RequiredArgsConstructor
public class FeedbackManagementController {

    private final FeedbackService feedbackService;

    @GetMapping
    public List<FeedbackSummary> getAll(@RequestParam(required = false) String status) {
        return feedbackService.findAll(status);
    }

    @PutMapping("/{id}/resolve")
    public FeedbackSummary resolve(@PathVariable Long id,
                                   @Valid @RequestBody FeedbackResolveRequest request,
                                   Authentication authentication) {
        return feedbackService.resolve(id, request, authentication.getName());
    }
}
