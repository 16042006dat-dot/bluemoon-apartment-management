package com.bluemoon.backend.dto.statistics;

import com.bluemoon.backend.enums.BillStatus;
import java.math.BigDecimal;
import java.util.List;

/**
 * Thống kê đóng góp: tổng thu, tỷ lệ hoàn thành (%), số liệu từng đợt và danh sách chưa nộp đủ.
 * totalCollected = requiredCollected (bắt buộc, gửi xe) + voluntaryCollected (tự nguyện); số hóa đơn, tỷ lệ và nợ chỉ tính khoản bắt buộc và gửi xe.
 * completionRate của đợt thu tự nguyện là null.
 */
public record ContributionStatistics(
        long totalApartments,
        long totalBills,
        long paidBills,
        long unpaidBills,
        long unpaidApartments,
        BigDecimal totalDue,
        BigDecimal totalCollected,
        BigDecimal requiredCollected,
        BigDecimal voluntaryCollected,
        BigDecimal totalOutstanding,
        double completionRate,
        List<PeriodStat> periods,
        List<UnpaidBill> unpaid
) {
    public record PeriodStat(
            Long feePeriodId,
            String name,
            String feeTypeName,
            long billCount,
            long paidCount,
            BigDecimal totalDue,
            BigDecimal totalCollected,
            Double completionRate
    ) {}

    public record UnpaidBill(
            Long billId,
            String apartmentCode,
            String ownerName,
            String phoneNumber,
            String feeTypeName,
            String feePeriodName,
            BigDecimal remaining,
            BillStatus status
    ) {}
}
