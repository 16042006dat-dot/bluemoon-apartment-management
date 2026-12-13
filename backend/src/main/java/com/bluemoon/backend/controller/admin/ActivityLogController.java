package com.bluemoon.backend.controller.admin;

import com.bluemoon.backend.entity.ActivityLog;
import com.bluemoon.backend.service.ActivityLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * [ADMIN] API xem nhật ký thao tác hệ thống / Audit Log (NFR-005).
 */
@RestController
@RequestMapping("/api/admin/activity-logs")
@RequiredArgsConstructor
public class ActivityLogController {

    private final ActivityLogService activityLogService;

    /** GET /api/admin/activity-logs?targetType=PAYMENT (targetType không bắt buộc). */
    @GetMapping
    public List<ActivityLog> getRecent(@RequestParam(required = false) String targetType) {
        return activityLogService.findRecent(targetType);
    }
}
