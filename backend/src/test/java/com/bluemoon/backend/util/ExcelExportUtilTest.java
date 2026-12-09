package com.bluemoon.backend.util;

import com.bluemoon.backend.entity.Apartment;
import com.bluemoon.backend.entity.FeePeriod;
import com.bluemoon.backend.entity.FeeType;
import com.bluemoon.backend.entity.Payment;
import com.bluemoon.backend.enums.PaymentStatus;
import com.bluemoon.backend.service.StatisticsService;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ExcelExportUtilTest {

    @Test
    void exportPaymentReport_createsSummaryAndDetailSheets() throws Exception {
        Apartment apt = new Apartment();
        apt.setApartmentCode("A0101");
        apt.setFloor(1);
        apt.setOwnerName("Nguyễn Văn A");
        FeeType type = new FeeType();
        type.setName("Phí dịch vụ");
        FeePeriod period = new FeePeriod();
        period.setName("Tháng 12/2026");

        Payment paid = new Payment();
        paid.setApartment(apt);
        paid.setFeeType(type);
        paid.setFeePeriod(period);
        paid.setAmountDue(new BigDecimal("500000"));
        paid.setAmountPaid(new BigDecimal("500000"));
        paid.setStatus(PaymentStatus.PAID);
        paid.setPaymentDate(LocalDateTime.now());

        Payment unpaid = new Payment();
        unpaid.setApartment(apt);
        unpaid.setFeeType(type);
        unpaid.setFeePeriod(period);
        unpaid.setAmountDue(new BigDecimal("300000"));

        StatisticsService.Summary summary = new StatisticsService.Summary(1L, 150, 2, 1, 1, 1,
                new BigDecimal("800000"), new BigDecimal("500000"), new BigDecimal("300000"));

        byte[] bytes = ExcelExportUtil.exportPaymentReport("Đợt thu: Tháng 12/2026", summary, List.of(paid, unpaid));

        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            assertEquals(2, wb.getNumberOfSheets());
            Sheet detail = wb.getSheet("Chi tiết");
            assertEquals("A0101", detail.getRow(1).getCell(2).getStringCellValue());
            // dòng TỔNG CỘNG ở cuối
            assertEquals(800000d, detail.getRow(3).getCell(6).getNumericCellValue());
            assertEquals(500000d, detail.getRow(3).getCell(7).getNumericCellValue());
        }
    }
}
