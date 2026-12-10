package com.bluemoon.backend.service;

import com.bluemoon.backend.dto.statistics.ContributionStatistics;
import com.bluemoon.backend.entity.Bill;
import com.bluemoon.backend.entity.FeePeriod;
import com.bluemoon.backend.enums.ApartmentStatus;
import com.bluemoon.backend.enums.BillStatus;
import com.bluemoon.backend.enums.ResidentStatus;
import com.bluemoon.backend.exception.NotFoundException;
import com.bluemoon.backend.repository.ApartmentRepository;
import com.bluemoon.backend.repository.BillRepository;
import com.bluemoon.backend.repository.FeePeriodRepository;
import com.bluemoon.backend.repository.PaymentRepository;
import com.bluemoon.backend.repository.ResidentRepository;
import com.bluemoon.backend.repository.VehicleRepository;
import com.bluemoon.backend.util.ExcelExportUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Thống kê đóng góp và xuất báo cáo Excel. */
@Service
@RequiredArgsConstructor
public class StatisticsService {

    private final BillRepository billRepository;
    private final PaymentRepository paymentRepository;
    private final ApartmentRepository apartmentRepository;
    private final FeePeriodRepository feePeriodRepository;
    private final ResidentRepository residentRepository;
    private final VehicleRepository vehicleRepository;

    /** File Excel đã tạo: tên file gợi ý + nội dung. */
    public record ExcelFile(String fileName, byte[] content) {}

    /** Số liệu tổng quan cho Dashboard Admin. */
    public record DashboardSummary(
            long totalApartments,
            long occupiedApartments,
            long emptyApartments,
            long totalResidents,
            long permanentResidents,
            long tempResidents,
            long tempAwayResidents,
            long activeVehicles,
            ContributionStatistics contributionSummary
    ) {}

    @Transactional(readOnly = true)
    public DashboardSummary getDashboard() {
        long totalApartments = apartmentRepository.count();
        long occupied = apartmentRepository.countByStatus(ApartmentStatus.OCCUPIED);
        long permanent = residentRepository.countByStatus(ResidentStatus.RESIDENT);
        long tempRes = residentRepository.countByStatus(ResidentStatus.TEMP_RESIDENT);
        long tempAway = residentRepository.countByStatus(ResidentStatus.TEMP_AWAY);
        return new DashboardSummary(
                totalApartments,
                occupied,
                Math.max(0, totalApartments - occupied),
                permanent + tempRes + tempAway,
                permanent,
                tempRes,
                tempAway,
                vehicleRepository.countByActiveTrue(),
                getContributions(null)
        );
    }

    /** feePeriodId = null nghĩa là tất cả đợt thu. */
    @Transactional(readOnly = true)
    public ContributionStatistics getContributions(Long feePeriodId) {
        return summarize(billRepository.search(feePeriodId, null, null), apartmentRepository.count());
    }

    @Transactional(readOnly = true)
    public ExcelFile exportExcel(Long feePeriodId) {
        String title = "Phạm vi: tất cả đợt thu";
        String fileName = "bao-cao-thu-phi-tat-ca.xlsx";
        if (feePeriodId != null) {
            FeePeriod period = feePeriodRepository.findWithFeeType(feePeriodId)
                    .orElseThrow(() -> new NotFoundException("Không tìm thấy đợt thu id=" + feePeriodId));
            title = "Đợt thu: " + period.getFeeType().getName() + " - " + period.getName();
            fileName = "bao-cao-thu-phi-dot-" + feePeriodId + ".xlsx";
        }
        List<Bill> bills = billRepository.search(feePeriodId, null, null);
        return new ExcelFile(fileName, ExcelExportUtil.exportReport(title,
                summarize(bills, apartmentRepository.count()), bills, paymentRepository.findForReport(feePeriodId)));
    }

    /**
     * Khoản tự nguyện vẫn tính vào số hóa đơn và tổng thu,
     * nhưng không nằm trong danh sách / số hộ chưa nộp vì hộ dân không bắt buộc phải nộp.
     */
    static ContributionStatistics summarize(List<Bill> bills, long totalApartments) {
        Map<Long, List<Bill>> byPeriod = new LinkedHashMap<>();
        bills.forEach(b -> byPeriod.computeIfAbsent(b.getFeePeriod().getId(), k -> new ArrayList<>()).add(b));

        List<ContributionStatistics.PeriodStat> periods = byPeriod.values().stream().map(list -> {
            FeePeriod period = list.getFirst().getFeePeriod();
            return new ContributionStatistics.PeriodStat(period.getId(), period.getName(), period.getFeeType().getName(),
                    list.size(), countPaid(list), sumDue(list), sumPaid(list), rate(list));
        }).toList();

        List<Bill> unpaid = bills.stream()
                .filter(b -> b.getAmountDue() != null && b.getStatus() != BillStatus.PAID).toList();

        return new ContributionStatistics(
                totalApartments,
                bills.size(),
                countPaid(bills),
                bills.size() - countPaid(bills),
                unpaid.stream().map(b -> b.getApartment().getId()).distinct().count(),
                sumDue(bills),
                sumPaid(bills),
                unpaid.stream().map(Bill::getRemaining).reduce(BigDecimal.ZERO, BigDecimal::add),
                rate(bills),
                periods,
                unpaid.stream().map(b -> new ContributionStatistics.UnpaidBill(
                        b.getId(), b.getApartment().getApartmentCode(), b.getApartment().getOwnerName(),
                        b.getApartment().getPhoneNumber(), b.getFeePeriod().getFeeType().getName(),
                        b.getFeePeriod().getName(), b.getRemaining(), b.getStatus())).toList());
    }

    private static long countPaid(List<Bill> bills) {
        return bills.stream().filter(b -> b.getStatus() == BillStatus.PAID).count();
    }

    private static BigDecimal sumDue(List<Bill> bills) {
        return bills.stream().map(Bill::getAmountDue).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal sumPaid(List<Bill> bills) {
        return bills.stream().map(Bill::getAmountPaid).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Tỷ lệ hóa đơn đã nộp đủ (%), làm tròn 1 chữ số. */
    private static double rate(List<Bill> bills) {
        return bills.isEmpty() ? 0 : Math.round(countPaid(bills) * 1000.0 / bills.size()) / 10.0;
    }
}
