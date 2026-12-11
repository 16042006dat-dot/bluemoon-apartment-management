package com.bluemoon.backend.service;

import com.bluemoon.backend.dto.statistics.ContributionStatistics;
import com.bluemoon.backend.dto.statistics.StatisticsFilter;
import com.bluemoon.backend.entity.Bill;
import com.bluemoon.backend.entity.FeePeriod;
import com.bluemoon.backend.entity.FeeType;
import com.bluemoon.backend.entity.Payment;
import com.bluemoon.backend.enums.ApartmentStatus;
import com.bluemoon.backend.enums.BillStatus;
import com.bluemoon.backend.enums.ResidentStatus;
import com.bluemoon.backend.exception.NotFoundException;
import com.bluemoon.backend.repository.ApartmentRepository;
import com.bluemoon.backend.repository.BillRepository;
import com.bluemoon.backend.repository.FeePeriodRepository;
import com.bluemoon.backend.repository.FeeTypeRepository;
import com.bluemoon.backend.repository.PaymentRepository;
import com.bluemoon.backend.repository.ResidentRepository;
import com.bluemoon.backend.repository.VehicleRepository;
import com.bluemoon.backend.util.ExcelExportUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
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
    private final FeeTypeRepository feeTypeRepository;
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
                vehicleRepository.countByActiveTrueAndDeletedAtIsNull(),
                getContributions(new StatisticsFilter(null, null, null))
        );
    }
    @Transactional(readOnly = true)
    public ContributionStatistics getContributions(StatisticsFilter filter) {
        return summarize(findBills(filter), apartmentRepository.count());
    }

    @Transactional(readOnly = true)
    public ExcelFile exportExcel(StatisticsFilter filter) {
        List<String> scope = new ArrayList<>();
        StringBuilder fileName = new StringBuilder("bao-cao-thu-phi");
        if (filter.feePeriodId() != null) {
            FeePeriod period = feePeriodRepository.findWithFeeType(filter.feePeriodId())
                    .orElseThrow(() -> new NotFoundException("Không tìm thấy đợt thu id=" + filter.feePeriodId()));
            scope.add("Đợt thu: " + period.getFeeType().getName() + " - " + period.getName());
            fileName.append("-dot-").append(period.getId());
        }
        if (filter.month() != null) {
            scope.add("Tháng " + filter.month().format(DateTimeFormatter.ofPattern("MM/yyyy")));
            fileName.append("-thang-").append(filter.month());
        }
        if (filter.feeTypeId() != null) {
            FeeType feeType = feeTypeRepository.findById(filter.feeTypeId())
                    .orElseThrow(() -> new NotFoundException("Không tìm thấy loại phí id=" + filter.feeTypeId()));
            scope.add("Loại phí: " + feeType.getName());
            fileName.append("-loai-").append(feeType.getId());
        }
        if (scope.isEmpty()) {
            scope.add("Phạm vi: tất cả đợt thu");
            fileName.append("-tat-ca");
        }
        List<Bill> bills = findBills(filter);
        List<Payment> payments = paymentRepository.findForReport(filter.feePeriodId()).stream()
                .filter(p -> filter.matches(p.getBill().getFeePeriod())).toList();
        return new ExcelFile(fileName + ".xlsx", ExcelExportUtil.exportReport(String.join(", ", scope),
                summarize(bills, apartmentRepository.count()), bills, payments));
    }

    private List<Bill> findBills(StatisticsFilter filter) {
        return billRepository.search(filter.feePeriodId(), null, null).stream()
                .filter(b -> filter.matches(b.getFeePeriod())).toList();
    }

    /**
     * Khoản tự nguyện chỉ tính vào tổng đã thu. Số hóa đơn, tỷ lệ hoàn thành và tổng nợ
     * chỉ tính trên hóa đơn bắt buộc và gửi xe.
     */
    static ContributionStatistics summarize(List<Bill> bills, long totalApartments) {
        List<Bill> required = bills.stream().filter(b -> b.getAmountDue() != null).toList();
        Map<Long, List<Bill>> byPeriod = new LinkedHashMap<>();
        bills.forEach(b -> byPeriod.computeIfAbsent(b.getFeePeriod().getId(), k -> new ArrayList<>()).add(b));

        List<ContributionStatistics.PeriodStat> periods = byPeriod.values().stream().map(list -> {
            FeePeriod period = list.getFirst().getFeePeriod();
            return new ContributionStatistics.PeriodStat(period.getId(), period.getName(), period.getFeeType().getName(),
                    list.size(), countPaid(list), sumDue(list), sumPaid(list),
                    list.getFirst().getAmountDue() == null ? null : rate(list));
        }).toList();

        List<Bill> unpaid = required.stream().filter(b -> b.getStatus() != BillStatus.PAID).toList();

        return new ContributionStatistics(
                totalApartments,
                required.size(),
                countPaid(required),
                unpaid.size(),
                unpaid.stream().map(b -> b.getApartment().getId()).distinct().count(),
                sumDue(bills),
                sumPaid(bills),
                sumPaid(required),
                sumPaid(bills).subtract(sumPaid(required)),
                unpaid.stream().map(Bill::getRemaining).reduce(BigDecimal.ZERO, BigDecimal::add),
                rate(required),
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
