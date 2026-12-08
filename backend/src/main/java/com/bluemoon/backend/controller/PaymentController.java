package com.bluemoon.backend.controller;

import com.bluemoon.backend.entity.Apartment;
import com.bluemoon.backend.entity.FeePeriod;
import com.bluemoon.backend.entity.FeeType;
import com.bluemoon.backend.entity.Payment;
import com.bluemoon.backend.repository.ApartmentRepository;
import com.bluemoon.backend.repository.FeePeriodRepository;
import com.bluemoon.backend.repository.FeeTypeRepository;
import com.bluemoon.backend.repository.PaymentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * API thu phí. Giai đoạn 2: logic viết trực tiếp trong Controller cho nhanh,
 * sẽ tách sang PaymentService ở giai đoạn 4.
 */
@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentRepository paymentRepository;
    private final ApartmentRepository apartmentRepository;
    private final FeeTypeRepository feeTypeRepository;
    private final FeePeriodRepository feePeriodRepository;

    public PaymentController(PaymentRepository paymentRepository,
                             ApartmentRepository apartmentRepository,
                             FeeTypeRepository feeTypeRepository,
                             FeePeriodRepository feePeriodRepository) {
        this.paymentRepository = paymentRepository;
        this.apartmentRepository = apartmentRepository;
        this.feeTypeRepository = feeTypeRepository;
        this.feePeriodRepository = feePeriodRepository;
    }

    /** Body cho API tạo phiếu thu hàng loạt. */
    public record GenerateRequest(Long feeTypeId, Long feePeriodId) {}

    /** Body cho API xác nhận thu tiền. */
    public record PayRequest(BigDecimal amountPaid, String collectedBy, String note) {}

    /** Danh sách phiếu thu, lọc theo ?periodId= và/hoặc ?status=PAID|UNPAID */
    @GetMapping
    public List<Payment> getAll(@RequestParam(required = false) Long periodId,
                                @RequestParam(required = false) String status) {
        List<Payment> payments = periodId != null
                ? paymentRepository.findByFeePeriodId(periodId)
                : paymentRepository.findAll();
        if (status != null && !status.isBlank()) {
            payments = payments.stream().filter(p -> status.equalsIgnoreCase(p.getStatus())).toList();
        }
        return payments;
    }

    @GetMapping("/{id}")
    public Payment getById(@PathVariable Long id) {
        return findOrThrow(id);
    }

    /**
     * Tạo phiếu thu UNPAID cho tất cả căn hộ theo 1 loại phí và 1 đợt thu.
     * Tiền phải nộp: PER_M2 = Diện tích x Đơn giá, FIXED = Đơn giá, VOLUNTARY = 0.
     * Căn hộ đã có phiếu cho cặp (loại phí, đợt thu) này sẽ được bỏ qua.
     */
    @PostMapping("/generate-all")
    @Transactional
    public ResponseEntity<Map<String, Object>> generateAll(@RequestBody GenerateRequest request) {
        if (request.feeTypeId() == null || request.feePeriodId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cần truyền feeTypeId và feePeriodId");
        }
        FeeType feeType = feeTypeRepository.findById(request.feeTypeId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Không tìm thấy loại phí id=" + request.feeTypeId()));
        FeePeriod feePeriod = feePeriodRepository.findById(request.feePeriodId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Không tìm thấy đợt thu id=" + request.feePeriodId()));

        List<Payment> newPayments = new ArrayList<>();
        int skipped = 0;
        for (Apartment apartment : apartmentRepository.findAll()) {
            if (paymentRepository.existsByApartmentIdAndFeeTypeIdAndFeePeriodId(
                    apartment.getId(), feeType.getId(), feePeriod.getId())) {
                skipped++;
                continue;
            }
            Payment payment = new Payment();
            payment.setApartment(apartment);
            payment.setFeeType(feeType);
            payment.setFeePeriod(feePeriod);
            payment.setAmountDue(calculateAmountDue(apartment, feeType));
            payment.setAmountPaid(BigDecimal.ZERO);
            payment.setStatus("UNPAID");
            newPayments.add(payment);
        }
        paymentRepository.saveAll(newPayments);

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "feeType", feeType.getName(),
                "feePeriod", feePeriod.getName(),
                "created", newPayments.size(),
                "skipped", skipped
        ));
    }

    /** Xác nhận thu tiền: chuyển phiếu sang PAID, lưu số tiền thực nộp, ngày nộp, người thu. */
    @PutMapping("/{id}/pay")
    @Transactional
    public Payment pay(@PathVariable Long id, @RequestBody PayRequest request) {
        Payment payment = findOrThrow(id);
        if ("PAID".equals(payment.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Phiếu thu id=" + id + " đã được thanh toán");
        }
        if (request.amountPaid() == null || request.amountPaid().compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Số tiền thực nộp phải >= 0");
        }

        payment.setAmountPaid(request.amountPaid().setScale(2, RoundingMode.HALF_UP));
        payment.setStatus("PAID");
        payment.setPaymentDate(LocalDateTime.now());
        payment.setCollectedBy(request.collectedBy());
        payment.setNote(request.note());
        return paymentRepository.save(payment);
    }

    // ------------------------------------------------------------------

    private BigDecimal calculateAmountDue(Apartment apartment, FeeType feeType) {
        BigDecimal unitPrice = feeType.getUnitPrice() == null ? BigDecimal.ZERO : feeType.getUnitPrice();
        BigDecimal amount = switch (feeType.getCalculationMethod()) {
            case "PER_M2" -> apartment.getArea().multiply(unitPrice);
            case "FIXED" -> unitPrice;
            default -> BigDecimal.ZERO; // VOLUNTARY: hộ dân tự quyết số tiền khi nộp
        };
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    private Payment findOrThrow(Long id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy phiếu thu id=" + id));
    }
}
