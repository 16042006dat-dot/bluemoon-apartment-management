package com.bluemoon.backend.service;

import com.bluemoon.backend.entity.Apartment;
import com.bluemoon.backend.entity.FeePeriod;
import com.bluemoon.backend.entity.FeeType;
import com.bluemoon.backend.entity.Payment;
import com.bluemoon.backend.enums.CalculationMethod;
import com.bluemoon.backend.enums.PaymentStatus;
import com.bluemoon.backend.exception.BadRequestException;
import com.bluemoon.backend.exception.ConflictException;
import com.bluemoon.backend.exception.NotFoundException;
import com.bluemoon.backend.repository.ApartmentRepository;
import com.bluemoon.backend.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Nghiệp vụ thu phí: tạo phiếu thu hàng loạt, xác nhận thu tiền.
 */
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final ApartmentRepository apartmentRepository;
    private final FeeService feeService;
    private final VehicleService vehicleService;

    /** Kết quả tạo phiếu thu hàng loạt. */
    public record GenerateResult(String feeType, String feePeriod, int created, int skipped) {}

    @Transactional(readOnly = true)
    public List<Payment> findAll(Long periodId, PaymentStatus status) {
        List<Payment> payments = periodId != null
                ? paymentRepository.findByFeePeriodId(periodId)
                : paymentRepository.findAll();
        if (status != null) {
            payments = payments.stream().filter(p -> p.getStatus() == status).toList();
        }
        return payments;
    }

    @Transactional(readOnly = true)
    public Payment findById(Long id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy phiếu thu id=" + id));
    }

    /**
     * Tạo phiếu thu UNPAID cho tất cả căn hộ theo 1 loại phí và 1 đợt thu.
     * Căn hộ đã có phiếu cho cặp (loại phí, đợt thu) này sẽ được bỏ qua.
     */
    @Transactional
    public GenerateResult generateAll(Long feeTypeId, Long feePeriodId) {
        if (feeTypeId == null || feePeriodId == null) {
            throw new BadRequestException("Cần truyền feeTypeId và feePeriodId");
        }
        FeeType feeType = feeService.findFeeType(feeTypeId);
        FeePeriod feePeriod = feeService.findFeePeriod(feePeriodId);

        List<Payment> newPayments = new ArrayList<>();
        int skipped = 0;
        for (Apartment apartment : apartmentRepository.findAll()) {
            if (paymentRepository.existsByApartmentIdAndFeeTypeIdAndFeePeriodId(
                    apartment.getId(), feeType.getId(), feePeriod.getId())) {
                skipped++;
                continue;
            }
            // Phí gửi xe: căn hộ không có xe đang gửi thì không tạo phiếu
            BigDecimal amountDue = calculateAmountDue(apartment, feeType);
            if (feeType.getCalculationMethod() == CalculationMethod.PER_VEHICLE && amountDue.signum() == 0) {
                skipped++;
                continue;
            }
            Payment payment = new Payment();
            payment.setApartment(apartment);
            payment.setFeeType(feeType);
            payment.setFeePeriod(feePeriod);
            payment.setAmountDue(amountDue);
            payment.setAmountPaid(BigDecimal.ZERO);
            payment.setStatus(PaymentStatus.UNPAID);
            newPayments.add(payment);
        }
        paymentRepository.saveAll(newPayments);

        return new GenerateResult(feeType.getName(), feePeriod.getName(), newPayments.size(), skipped);
    }

    /** Xác nhận thu tiền: chuyển phiếu sang PAID, lưu số tiền thực nộp, ngày nộp, người thu. */
    @Transactional
    public Payment pay(Long id, BigDecimal amountPaid, String collectedBy, String note) {
        Payment payment = findById(id);
        if (payment.getStatus() == PaymentStatus.PAID) {
            throw new ConflictException("Phiếu thu id=" + id + " đã được thanh toán");
        }
        if (amountPaid == null || amountPaid.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Số tiền thực nộp phải >= 0");
        }

        payment.setAmountPaid(amountPaid.setScale(2, RoundingMode.HALF_UP));
        payment.setStatus(PaymentStatus.PAID);
        payment.setPaymentDate(LocalDateTime.now());
        payment.setCollectedBy(collectedBy);
        payment.setNote(note);
        return paymentRepository.save(payment);
    }

    /**
     * Tính tiền phải nộp:
     * PER_M2 = Diện tích x Đơn giá, FIXED = Đơn giá, VOLUNTARY = 0 (hộ dân tự quyết khi nộp).
     */
    public BigDecimal calculateAmountDue(Apartment apartment, FeeType feeType) {
        BigDecimal unitPrice = feeType.getUnitPrice() == null ? BigDecimal.ZERO : feeType.getUnitPrice();
        BigDecimal amount = switch (feeType.getCalculationMethod()) {
            case PER_M2 -> apartment.getArea().multiply(unitPrice);
            case FIXED -> unitPrice;
            case VOLUNTARY -> BigDecimal.ZERO;
            case PER_VEHICLE -> vehicleService.calculateMonthlyFee(apartment.getId());
        };
        return amount.setScale(2, RoundingMode.HALF_UP);
    }
}
