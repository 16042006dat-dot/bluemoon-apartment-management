package com.bluemoon.backend.controller.user;

import com.bluemoon.backend.dto.apartment.ApartmentDetail;
import com.bluemoon.backend.dto.bill.BillDetail;
import com.bluemoon.backend.dto.bill.BillSummary;
import com.bluemoon.backend.dto.feedback.FeedbackCreateRequest;
import com.bluemoon.backend.dto.feedback.FeedbackSummary;
import com.bluemoon.backend.dto.notification.NotificationSummary;
import com.bluemoon.backend.dto.vehicle.VehicleSummary;
import com.bluemoon.backend.service.FeedbackService;
import com.bluemoon.backend.service.NotificationService;
import com.bluemoon.backend.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/** [USER] API cho cư dân: chỉ xem / gửi phản ánh thuộc căn hộ mình (xác định theo Token). */
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class ResidentController {

    private final UserService userService;
    private final FeedbackService feedbackService;
    private final NotificationService notificationService;

    @GetMapping("/my-apartment")
    public ApartmentDetail myApartment(Authentication authentication) {
        return userService.getMyApartment(authentication.getName());
    }

    @GetMapping("/my-bills")
    public List<BillSummary> myBills(Authentication authentication) {
        return userService.getMyBills(authentication.getName());
    }

    @GetMapping("/my-bills/{id}")
    public BillDetail myBillDetail(@PathVariable Long id, Authentication authentication) {
        return userService.getMyBillDetail(authentication.getName(), id);
    }

    /** Cư dân tải ảnh chứng từ đã chuyển khoản lên thư mục image/payment-proofs. */
    @PostMapping(value = "/my-bills/{id}/proof", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public BillSummary uploadBillProof(@PathVariable Long id,
                                       @RequestParam("file") MultipartFile file,
                                       @RequestParam(value = "note", required = false) String note,
                                       Authentication authentication) {
        return userService.uploadMyBillProof(authentication.getName(), id, file, note);
    }

    @GetMapping("/my-vehicles")
    public List<VehicleSummary> myVehicles(Authentication authentication) {
        return userService.getMyVehicles(authentication.getName());
    }

    @GetMapping("/my-feedbacks")
    public List<FeedbackSummary> myFeedbacks(Authentication authentication) {
        return feedbackService.findMine(authentication.getName());
    }

    @PostMapping("/my-feedbacks")
    @ResponseStatus(HttpStatus.CREATED)
    public FeedbackSummary createFeedback(@Valid @RequestBody FeedbackCreateRequest request,
                                          Authentication authentication) {
        return feedbackService.create(authentication.getName(), request);
    }

    @GetMapping("/my-notifications")
    public List<NotificationSummary> myNotifications(Authentication authentication) {
        return notificationService.getMyNotifications(authentication.getName());
    }

    @PutMapping("/my-notifications/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAllNotificationsRead(Authentication authentication) {
        notificationService.markAllRead(authentication.getName());
    }
}
