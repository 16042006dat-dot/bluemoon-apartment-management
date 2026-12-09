package com.bluemoon.backend.service;

import com.bluemoon.backend.enums.PaymentStatus;
import com.bluemoon.backend.repository.ApartmentRepository;
import com.bluemoon.backend.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Nghiệp vụ thống kê thu phí.
 */
@Service
@RequiredArgsConstructor
public class StatisticsService {

    private final PaymentRepository paymentRepository;
    private final ApartmentRepository apartmentRepository;

    /** Số liệu tổng hợp; periodId = null nghĩa là tất cả đợt thu. */
    public record Summary(
            Long periodId,
            long totalApartments,
            long totalPayments,
            long paidCount,
            long unpaidCount,
            long unpaidApartments,
            BigDecimal totalAmountDue,
            BigDecimal totalAmountCollected,
            BigDecimal totalAmountOutstanding
    ) {}

    @Transactional(readOnly = true)
    public Summary getSummary(Long periodId) {
        long paidCount = paymentRepository.countByStatusInPeriod(PaymentStatus.PAID, periodId);
        long unpaidCount = paymentRepository.countByStatusInPeriod(PaymentStatus.UNPAID, periodId);
        return new Summary(
                periodId,
                apartmentRepository.count(),
                paidCount + unpaidCount,
                paidCount,
                unpaidCount,
                paymentRepository.countApartmentsByStatus(PaymentStatus.UNPAID, periodId),
                paymentRepository.sumAmountDue(periodId),
                paymentRepository.sumAmountPaidByStatus(PaymentStatus.PAID, periodId),
                paymentRepository.sumAmountDueByStatus(PaymentStatus.UNPAID, periodId)
        );
    }
}
