package com.bluemoon.backend.controller;

import com.bluemoon.backend.repository.ApartmentRepository;
import com.bluemoon.backend.repository.PaymentRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * API thống kê thu phí.
 */
@RestController
@RequestMapping("/api/statistics")
public class StatisticsController {

    private final PaymentRepository paymentRepository;
    private final ApartmentRepository apartmentRepository;

    public StatisticsController(PaymentRepository paymentRepository, ApartmentRepository apartmentRepository) {
        this.paymentRepository = paymentRepository;
        this.apartmentRepository = apartmentRepository;
    }

    /**
     * Tổng hợp: số phiếu PAID/UNPAID, tổng tiền phải thu, đã thu, còn nợ, số hộ chưa đóng.
     * GET /api/statistics/summary            -> tất cả đợt thu
     * GET /api/statistics/summary?periodId=1 -> 1 đợt thu
     */
    @GetMapping("/summary")
    public Map<String, Object> summary(@RequestParam(required = false) Long periodId) {
        long paidCount = paymentRepository.countByStatusInPeriod("PAID", periodId);
        long unpaidCount = paymentRepository.countByStatusInPeriod("UNPAID", periodId);
        BigDecimal totalDue = paymentRepository.sumAmountDue(periodId);
        BigDecimal totalCollected = paymentRepository.sumAmountPaid(periodId);
        BigDecimal totalOutstanding = paymentRepository.sumAmountUnpaid(periodId);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("periodId", periodId);
        result.put("totalApartments", apartmentRepository.count());
        result.put("totalPayments", paidCount + unpaidCount);
        result.put("paidCount", paidCount);
        result.put("unpaidCount", unpaidCount);
        result.put("unpaidApartments", paymentRepository.countUnpaidApartments(periodId));
        result.put("totalAmountDue", totalDue);
        result.put("totalAmountCollected", totalCollected);
        result.put("totalAmountOutstanding", totalOutstanding);
        return result;
    }
}
