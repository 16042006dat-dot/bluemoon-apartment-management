package com.bluemoon.backend.controller.admin;

import com.bluemoon.backend.entity.Payment;
import com.bluemoon.backend.enums.PaymentStatus;
import com.bluemoon.backend.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

/**
 * [ADMIN] API thu phí. Logic nghiệp vụ nằm trong PaymentService.
 */
@RestController
@RequestMapping("/api/admin/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    /** Body cho API tạo phiếu thu hàng loạt. */
    public record GenerateRequest(Long feeTypeId, Long feePeriodId) {}

    /** Body cho API xác nhận thu tiền. */
    public record PayRequest(BigDecimal amountPaid, String collectedBy, String note) {}

    /** Danh sách phiếu thu, lọc theo ?periodId= và/hoặc ?status=PAID|UNPAID */
    @GetMapping
    public List<Payment> getAll(@RequestParam(required = false) Long periodId,
                                @RequestParam(required = false) PaymentStatus status) {
        return paymentService.findAll(periodId, status);
    }

    @GetMapping("/{id}")
    public Payment getById(@PathVariable Long id) {
        return paymentService.findById(id);
    }

    @PostMapping("/generate-all")
    public ResponseEntity<PaymentService.GenerateResult> generateAll(@RequestBody GenerateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(paymentService.generateAll(request.feeTypeId(), request.feePeriodId()));
    }

    @PutMapping("/{id}/pay")
    public Payment pay(@PathVariable Long id, @RequestBody PayRequest request) {
        return paymentService.pay(id, request.amountPaid(), request.collectedBy(), request.note());
    }
}
