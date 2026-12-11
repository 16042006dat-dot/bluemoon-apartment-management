package com.bluemoon.backend.service;

import com.bluemoon.backend.dto.feedback.FeedbackCreateRequest;
import com.bluemoon.backend.dto.feedback.FeedbackResolveRequest;
import com.bluemoon.backend.dto.feedback.FeedbackSummary;
import com.bluemoon.backend.entity.Apartment;
import com.bluemoon.backend.entity.Feedback;
import com.bluemoon.backend.entity.User;
import com.bluemoon.backend.exception.NotFoundException;
import com.bluemoon.backend.repository.FeedbackRepository;
import com.bluemoon.backend.repository.UserRepository;
import com.bluemoon.backend.util.SearchUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Nghiệp vụ phản ánh / báo sai thông tin từ cư dân (US13). */
@Service
@RequiredArgsConstructor
public class FeedbackService {

    private static final Set<String> ALLOWED_CATEGORIES = Set.of("RESIDENT_INFO", "BILLING", "VEHICLE", "OTHER");

    private final FeedbackRepository feedbackRepository;
    private final UserRepository userRepository;
    private final ActivityLogService activityLogService;

    @Transactional(readOnly = true)
    public List<FeedbackSummary> findAll(String status) {
        String normalized = SearchUtil.trimToNull(status);
        return feedbackRepository.findAllWithApartment(normalized == null ? null : normalized.toUpperCase(Locale.ROOT))
                .stream().map(FeedbackSummary::from).toList();
    }

    @Transactional(readOnly = true)
    public List<FeedbackSummary> findMine(String username) {
        Apartment apartment = requireUserApartment(username);
        return feedbackRepository.findByApartmentIdOrderByCreatedAtDesc(apartment.getId())
                .stream().map(FeedbackSummary::from).toList();
    }

    @Transactional
    public FeedbackSummary create(String username, FeedbackCreateRequest request) {
        Apartment apartment = requireUserApartment(username);
        String cat = SearchUtil.trimToNull(request.category());
        String category = (cat != null && ALLOWED_CATEGORIES.contains(cat.toUpperCase(Locale.ROOT)))
                ? cat.toUpperCase(Locale.ROOT)
                : "RESIDENT_INFO";

        Feedback feedback = new Feedback();
        feedback.setApartment(apartment);
        feedback.setUsername(username);
        feedback.setCategory(category);
        feedback.setTitle(request.title().trim());
        feedback.setContent(request.content().trim());
        feedback.setStatus("PENDING");
        Feedback saved = feedbackRepository.save(feedback);

        activityLogService.recordForUser(username, "CREATE", "FEEDBACK",
                "Cư dân căn hộ " + apartment.getApartmentCode() + " gửi phản ánh: " + saved.getTitle());
        return FeedbackSummary.from(saved);
    }

    @Transactional
    public FeedbackSummary resolve(Long id, FeedbackResolveRequest request, String adminUsername) {
        Feedback feedback = feedbackRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy phản ánh id=" + id));
        feedback.setStatus("RESOLVED");
        feedback.setAdminReply(request.adminReply().trim());
        feedback.setResolvedBy(adminUsername);
        feedback.setResolvedAt(LocalDateTime.now());
        Feedback saved = feedbackRepository.save(feedback);

        activityLogService.recordForUser(adminUsername, "UPDATE", "FEEDBACK",
                "Xử lý phản ánh #" + saved.getId() + " của căn hộ " + saved.getApartment().getApartmentCode());
        return FeedbackSummary.from(saved);
    }

    private Apartment requireUserApartment(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản: " + username));
        if (user.getApartment() == null) {
            throw new NotFoundException("Tài khoản chưa được gắn với căn hộ nào");
        }
        return user.getApartment();
    }
}
