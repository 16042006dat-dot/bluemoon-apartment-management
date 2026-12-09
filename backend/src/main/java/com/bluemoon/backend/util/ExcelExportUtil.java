package com.bluemoon.backend.util;

import com.bluemoon.backend.entity.Payment;
import com.bluemoon.backend.enums.PaymentStatus;
import com.bluemoon.backend.service.StatisticsService;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;

/**
 * Tạo file Excel báo cáo thu phí (Apache POI) gồm 2 sheet:
 *  - "Tổng hợp": số phiếu, số căn còn nợ, tổng phải thu / đã thu / còn nợ
 *  - "Chi tiết": từng phiếu thu
 */
public final class ExcelExportUtil {

    private static final String MONEY_FORMAT = "#,##0";
    private static final String DATE_TIME_FORMAT = "dd/MM/yyyy HH:mm";

    private static final String[] DETAIL_HEADERS = {
            "STT", "Đợt thu", "Mã căn hộ", "Tầng", "Chủ hộ", "Loại phí",
            "Phải nộp (VNĐ)", "Đã nộp (VNĐ)", "Trạng thái", "Ngày nộp", "Người thu", "Ghi chú"
    };

    private ExcelExportUtil() {
    }

    public static byte[] exportPaymentReport(String title, StatisticsService.Summary summary, List<Payment> payments) {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Styles s = new Styles(wb);
            writeSummarySheet(wb, s, title, summary);
            writeDetailSheet(wb, s, payments);
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Không tạo được file Excel", e);
        }
    }

    private static void writeSummarySheet(Workbook wb, Styles s, String title, StatisticsService.Summary sum) {
        Sheet sheet = wb.createSheet("Tổng hợp");
        Row titleRow = sheet.createRow(0);
        cell(titleRow, 0, "BÁO CÁO THU PHÍ CHUNG CƯ BLUEMOON", s.title);
        cell(sheet.createRow(1), 0, title, null);
        Row timeRow = sheet.createRow(2);
        cell(timeRow, 0, "Ngày xuất", null);
        dateCell(timeRow, 1, LocalDateTime.now(), s.dateTime);

        Object[][] rows = {
                {"Tổng số căn hộ", sum.totalApartments(), null},
                {"Tổng số phiếu thu", sum.totalPayments(), null},
                {"Số phiếu đã đóng", sum.paidCount(), null},
                {"Số phiếu chưa đóng", sum.unpaidCount(), null},
                {"Số căn hộ còn nợ", sum.unpaidApartments(), null},
                {"Tổng phải thu (VNĐ)", null, sum.totalAmountDue()},
                {"Tổng đã thu (VNĐ)", null, sum.totalAmountCollected()},
                {"Tổng còn nợ (VNĐ)", null, sum.totalAmountOutstanding()},
        };
        int r = 4;
        for (Object[] data : rows) {
            Row row = sheet.createRow(r++);
            cell(row, 0, (String) data[0], s.label);
            if (data[2] != null) {
                moneyCell(row, 1, (BigDecimal) data[2], s.money);
            } else {
                row.createCell(1).setCellValue(((Number) data[1]).doubleValue());
            }
        }
        sheet.setColumnWidth(0, 28 * 256);
        sheet.setColumnWidth(1, 22 * 256);
    }

    private static void writeDetailSheet(Workbook wb, Styles s, List<Payment> payments) {
        Sheet sheet = wb.createSheet("Chi tiết");
        Row header = sheet.createRow(0);
        for (int i = 0; i < DETAIL_HEADERS.length; i++) {
            cell(header, i, DETAIL_HEADERS[i], s.header);
        }

        int r = 1;
        BigDecimal totalDue = BigDecimal.ZERO;
        BigDecimal totalPaid = BigDecimal.ZERO;
        for (Payment p : payments) {
            Row row = sheet.createRow(r);
            row.createCell(0).setCellValue(r);
            cell(row, 1, p.getFeePeriod().getName(), null);
            cell(row, 2, p.getApartment().getApartmentCode(), null);
            row.createCell(3).setCellValue(p.getApartment().getFloor() == null ? 0 : p.getApartment().getFloor());
            cell(row, 4, p.getApartment().getOwnerName(), null);
            cell(row, 5, p.getFeeType().getName(), null);
            moneyCell(row, 6, p.getAmountDue(), s.money);
            moneyCell(row, 7, p.getAmountPaid(), s.money);
            cell(row, 8, p.getStatus().getLabel(), p.getStatus() == PaymentStatus.PAID ? s.paid : s.unpaid);
            dateCell(row, 9, p.getPaymentDate(), s.dateTime);
            cell(row, 10, p.getCollectedBy(), null);
            cell(row, 11, p.getNote(), null);
            totalDue = totalDue.add(nz(p.getAmountDue()));
            totalPaid = totalPaid.add(nz(p.getAmountPaid()));
            r++;
        }

        Row total = sheet.createRow(r);
        cell(total, 5, "TỔNG CỘNG", s.label);
        moneyCell(total, 6, totalDue, s.moneyBold);
        moneyCell(total, 7, totalPaid, s.moneyBold);

        int[] widths = {6, 18, 12, 7, 22, 22, 16, 16, 12, 17, 18, 24};
        for (int i = 0; i < widths.length; i++) {
            sheet.setColumnWidth(i, widths[i] * 256);
        }
        sheet.createFreezePane(0, 1);
        if (r > 1) {
            sheet.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(0, r - 1, 0, DETAIL_HEADERS.length - 1));
        }
    }

    // ----------------------------- Helpers -----------------------------

    private static void cell(Row row, int col, String value, CellStyle style) {
        Cell c = row.createCell(col);
        c.setCellValue(value == null ? "" : value);
        if (style != null) c.setCellStyle(style);
    }

    private static void moneyCell(Row row, int col, BigDecimal value, CellStyle style) {
        Cell c = row.createCell(col);
        c.setCellValue(nz(value).doubleValue());
        c.setCellStyle(style);
    }

    private static void dateCell(Row row, int col, LocalDateTime value, CellStyle style) {
        Cell c = row.createCell(col);
        if (value != null) {
            c.setCellValue(Date.from(value.atZone(ZoneId.systemDefault()).toInstant()));
            c.setCellStyle(style);
        }
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    /** Gom các style dùng chung (mỗi workbook chỉ nên tạo ít style). */
    private static final class Styles {
        final CellStyle title, header, label, money, moneyBold, dateTime, paid, unpaid;

        Styles(Workbook wb) {
            DataFormat fmt = wb.createDataFormat();

            Font bold = wb.createFont();
            bold.setBold(true);
            Font titleFont = wb.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 14);
            Font white = wb.createFont();
            white.setBold(true);
            white.setColor(IndexedColors.WHITE.getIndex());
            Font green = wb.createFont();
            green.setColor(IndexedColors.GREEN.getIndex());
            Font red = wb.createFont();
            red.setColor(IndexedColors.RED.getIndex());

            title = wb.createCellStyle();
            title.setFont(titleFont);

            header = wb.createCellStyle();
            header.setFont(white);
            header.setFillForegroundColor(IndexedColors.ROYAL_BLUE.getIndex());
            header.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            header.setAlignment(HorizontalAlignment.CENTER);
            header.setWrapText(true);

            label = wb.createCellStyle();
            label.setFont(bold);

            money = wb.createCellStyle();
            money.setDataFormat(fmt.getFormat(MONEY_FORMAT));

            moneyBold = wb.createCellStyle();
            moneyBold.setDataFormat(fmt.getFormat(MONEY_FORMAT));
            moneyBold.setFont(bold);

            dateTime = wb.createCellStyle();
            dateTime.setDataFormat(fmt.getFormat(DATE_TIME_FORMAT));

            paid = wb.createCellStyle();
            paid.setFont(green);
            unpaid = wb.createCellStyle();
            unpaid.setFont(red);
        }
    }
}
