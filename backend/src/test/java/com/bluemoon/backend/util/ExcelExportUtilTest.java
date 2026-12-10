package com.bluemoon.backend.util;

import com.bluemoon.backend.dto.statistics.ContributionStatistics;
import com.bluemoon.backend.entity.*;
import com.bluemoon.backend.enums.BillStatus;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ExcelExportUtilTest {

    @Test
    void exportReport_createsSummaryDetailAndHistorySheets() throws Exception {
        Apartment apartment = new Apartment();
        apartment.setApartmentCode("A0101");
        apartment.setFloor(1);
        apartment.setOwnerName("Nguyễn Văn A");
        FeeType type = new FeeType();
        type.setName("Phí dịch vụ");
        FeePeriod period = new FeePeriod();
        period.setFeeType(type);
        period.setName("Tháng 12/2026");
        period.setUnitPrice(new BigDecimal("7000"));

        Bill paid = bill(apartment, period, "500000", "500000", BillStatus.PAID);
        Bill unpaid = bill(apartment, period, "300000", "0", BillStatus.UNPAID);
        User collector = new User();
        collector.setUsername("ketoan");
        Payment payment = new Payment();
        payment.setBill(paid);
        payment.setAmountPaid(new BigDecimal("500000"));
        payment.setPaymentDate(LocalDate.of(2026, 12, 5));
        payment.setCollector(collector);

        ContributionStatistics stats = new ContributionStatistics(50, 2, 1, 1, 1, new BigDecimal("800000"),
                new BigDecimal("500000"), new BigDecimal("500000"), BigDecimal.ZERO, new BigDecimal("300000"), 50, List.of(), List.of());
        byte[] bytes = ExcelExportUtil.exportReport("Đợt thu: Tháng 12/2026", stats, List.of(paid, unpaid), List.of(payment));

        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            assertEquals(3, wb.getNumberOfSheets());
            Sheet detail = wb.getSheet("Chi tiết");
            assertEquals("A0101", detail.getRow(1).getCell(3).getStringCellValue());
            // dòng TỔNG CỘNG ở cuối
            assertEquals(800000d, detail.getRow(3).getCell(8).getNumericCellValue());
            assertEquals(500000d, detail.getRow(3).getCell(9).getNumericCellValue());
            assertEquals(300000d, detail.getRow(3).getCell(10).getNumericCellValue());
            assertEquals("ketoan", wb.getSheet("Lịch sử nộp tiền").getRow(1).getCell(6).getStringCellValue());
        }
    }

    private static Bill bill(Apartment apartment, FeePeriod period, String due, String paid, BillStatus status) {
        Bill bill = new Bill();
        bill.setApartment(apartment);
        bill.setFeePeriod(period);
        bill.setQuantity(BigDecimal.ONE);
        bill.setAmountDue(new BigDecimal(due));
        bill.setAmountPaid(new BigDecimal(paid));
        bill.setStatus(status);
        return bill;
    }
}
