package com.bluemoon.backend.service;

import com.bluemoon.backend.entity.ActivityLog;
import com.bluemoon.backend.repository.ActivityLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * Dịch vụ ghi và tra cứu nhật ký thao tác hệ thống (NFR-005).
 */
@Service
@RequiredArgsConstructor
public class ActivityLogService {

    private final ActivityLogRepository activityLogRepository;

    @Transactional(readOnly = true)
    public List<ActivityLog> findRecent(String targetType) {
        if (targetType != null && !targetType.isBlank()) {
            return activityLogRepository.findTop100ByTargetTypeOrderByCreatedAtDesc(
                    targetType.trim().toUpperCase(Locale.ROOT));
        }
        return activityLogRepository.findTop100ByOrderByCreatedAtDesc();
    }

    /** Ghi log thao tác với tài khoản đang đăng nhập hiện tại. */
    @Transactional
    public void record(String action, String targetType, String description) {
        recordForUser(currentUsername(), action, targetType, description);
    }

    /** Ghi log thao tác cho một username cụ thể. */
    @Transactional
    public void recordForUser(String username, String action, String targetType, String description) {
        ActivityLog log = new ActivityLog();
        log.setUsername(username == null || username.isBlank() ? "system" : username);
        log.setAction(action);
        log.setTargetType(targetType);
        log.setDescription(truncate(description, 255));
        activityLogRepository.save(log);
    }

    private static String currentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return "system";
        }
        return auth.getName();
    }

    private static String truncate(String text, int max) {
        if (text == null) return "";
        return text.length() <= max ? text : text.substring(0, max - 3) + "...";
    }
}
