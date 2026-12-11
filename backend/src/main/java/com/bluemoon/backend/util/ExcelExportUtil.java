package com.bluemoon.backend.util;

import com.bluemoon.backend.dto.statistics.ContributionStatistics;
import com.bluemoon.backend.entity.Apartment;
import com.bluemoon.backend.entity.Bill;
import com.bluemoon.backend.entity.Payment;
import com.bluemoon.backend.entity.Resident;
import com.bluemoon.backend.entity.Vehicle;
import com.bluemoon.backend.enums.ApartmentStatus;
import com.bluemoon.backend.enums.BillStatus;
import com.bluemoon.backend.enums.ResidentStatus;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Tạo file Excel báo cáo thu phí gồm 3 sheet:
 * "Tổng hợp", "Chi tiết" (từng hóa đơn) và "Lịch sử nộp tiền".
 */
public final class ExcelExportUtil {

    private static final String[] BILL_HEADERS = {"STT", "Loại phí", "Đợt thu", "Mã căn hộ", "Tầng", "Chủ hộ",
            "Số lượng", "Đơn giá", "Phải nộp (VNĐ)", "Đã nộp (VNĐ)", "Còn thiếu (VNĐ)", "Trạng thái", "Ghi chú"};
    private static final int[] BILL_WIDTHS = {6, 22, 18, 12, 7, 24, 10, 14, 16, 16, 16, 16, 50};
    private static final String[] PAYMENT_HEADERS = {"STT", "Ngày nộp", "Mã căn hộ", "Loại phí", "Đợt thu",
            "Số tiền (VNĐ)", "Người thu", "Ghi chú"};
    private static final int[] PAYMENT_WIDTHS = {6, 13, 12, 22, 18, 16, 24, 30};

    private static final String[] RESIDENT_HEADERS = {
            "STT", "Mã căn hộ", "Họ tên", "Giới tính", "Ngày sinh", "Số CCCD/CMND",
            "Quan hệ", "Tình trạng cư trú", "Từ ngày", "Đến ngày", "Ghi chú tạm trú/vắng"
    };
    private static final int[] RESIDENT_WIDTHS = {6, 12, 24, 10, 14, 18, 16, 16, 14, 14, 28};

    private static final String[] APARTMENT_HEADERS = {
            "STT", "Mã căn hộ", "Tầng", "Diện tích (m²)", "Chủ hộ", "Số điện thoại", "Số nhân khẩu", "Trạng thái"
    };
    private static final int[] APARTMENT_WIDTHS = {6, 12, 8, 14, 24, 16, 14, 14};

    private static final String[] VEHICLE_HEADERS = {
            "STT", "Biển số", "Loại xe", "Hãng / Màu", "Mã căn hộ", "Chủ hộ", "Trạng thái"
    };
    private static final int[] VEHICLE_WIDTHS = {6, 16, 12, 20, 12, 24, 14};

    private ExcelExportUtil() {
    }

    public static byte[] exportReport(String title, ContributionStatistics stats, List<Bill> bills, List<Payment> payments) {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Styles styles = new Styles(wb);
            writeSummary(wb.createSheet("Tổng hợp"), styles, title, stats);
            writeBills(wb.createSheet("Chi tiết"), styles, bills);
            writePayments(wb.createSheet("Lịch sử nộp tiền"), styles, payments);
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Không tạo được file Excel", e);
        }
    }

    /** Xuất báo cáo nhân khẩu & tạm trú/tạm vắng ra file Excel. */
    public static byte[] exportResidentReport(String title, List<Resident> residents) {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Styles styles = new Styles(wb);
            writeResidentSummary(wb.createSheet("Tổng hợp"), styles, title, residents);
            writeResidents(wb.createSheet("Danh sách nhân khẩu"), styles, residents);
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Không tạo được file Excel báo cáo nhân khẩu", e);
        }
    }

    /** Xuất danh sách căn hộ ra file Excel. */
    public static byte[] exportApartmentReport(List<Apartment> apartments) {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Styles styles = new Styles(wb);
            Sheet sheet = wb.createSheet("Danh sách căn hộ");
            header(sheet, styles, APARTMENT_HEADERS, APARTMENT_WIDTHS, apartments.size());
            int r = 1;
            for (Apartment a : apartments) {
                Row row = sheet.createRow(r);
                number(row, 0, r++, null);
                text(row, 1, a.getApartmentCode(), null);
                number(row, 2, a.getFloor(), null);
                number(row, 3, a.getArea(), null);
                text(row, 4, a.getOwnerName(), null);
                text(row, 5, a.getPhoneNumber(), null);
                number(row, 6, a.getNumberOfMembers(), null);
                text(row, 7, a.getStatus() == ApartmentStatus.OCCUPIED ? "Đang ở" : "Trống", null);
            }
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Không tạo được file Excel danh sách căn hộ", e);
        }
    }

    /** Xuất danh sách phương tiện ra file Excel. */
    public static byte[] exportVehicleReport(List<Vehicle> vehicles) {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Styles styles = new Styles(wb);
            Sheet sheet = wb.createSheet("Danh sách phương tiện");
            header(sheet, styles, VEHICLE_HEADERS, VEHICLE_WIDTHS, vehicles.size());
            int r = 1;
            for (Vehicle v : vehicles) {
                Row row = sheet.createRow(r);
                number(row, 0, r++, null);
                text(row, 1, v.getLicensePlate(), null);
                text(row, 2, v.getVehicleType() == null ? "" : v.getVehicleType().getLabel(), null);
                text(row, 3, v.getBrand(), null);
                text(row, 4, v.getApartment() == null ? "" : v.getApartment().getApartmentCode(), null);
                text(row, 5, v.getApartment() == null ? "" : v.getApartment().getOwnerName(), null);
                boolean active = Boolean.TRUE.equals(v.getActive());
                text(row, 6, active ? "Đang gửi" : "Ngừng gửi", active ? styles.green : styles.red);
            }
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Không tạo được file Excel danh sách phương tiện", e);
        }
    }

    private static void writeResidentSummary(Sheet sheet, Styles s, String title, List<Resident> residents) {
        text(sheet.createRow(0), 0, "BÁO CÁO NHÂN KHẨU CHUNG CƯ BLUEMOON", s.title);
        text(sheet.createRow(1), 0, title, null);
        Row exported = sheet.createRow(2);
        text(exported, 0, "Ngày xuất", null);
        date(exported, 1, LocalDate.now(), s);

        long thuongTru = residents.stream().filter(r -> r.getStatus() == ResidentStatus.RESIDENT).count();
        long tamTru = residents.stream().filter(r -> r.getStatus() == ResidentStatus.TEMP_RESIDENT).count();
        long tamVang = residents.stream().filter(r -> r.getStatus() == ResidentStatus.TEMP_AWAY).count();
        long nam = residents.stream().filter(r -> "Nam".equalsIgnoreCase(r.getGender())).count();
        long nu = residents.stream().filter(r -> "Nữ".equalsIgnoreCase(r.getGender())).count();

        int r = 4;
        r = line(sheet, r, s, "Tổng số nhân khẩu", residents.size(), null);
        r = line(sheet, r, s, "Thường trú", thuongTru, null);
        r = line(sheet, r, s, "Tạm trú", tamTru, null);
        r = line(sheet, r, s, "Tạm vắng", tamVang, null);
        r = line(sheet, r, s, "Giới tính Nam", nam, null);
        line(sheet, r, s, "Giới tính Nữ", nu, null);
        sheet.setColumnWidth(0, 26 * 256);
        sheet.setColumnWidth(1, 18 * 256);
    }

    private static void writeResidents(Sheet sheet, Styles s, List<Resident> residents) {
        header(sheet, s, RESIDENT_HEADERS, RESIDENT_WIDTHS, residents.size());
        int r = 1;
        for (Resident res : residents) {
            Row row = sheet.createRow(r);
            row.createCell(0).setCellValue(r++);
            text(row, 1, res.getApartment() == null ? "" : res.getApartment().getApartmentCode(), null);
            text(row, 2, res.getFullName(), null);
            text(row, 3, res.getGender(), null);
            date(row, 4, res.getDob(), s);
            text(row, 5, res.getIdCard(), null);
            text(row, 6, res.getRelation(), null);
            text(row, 7, res.getStatus() == null ? "" : res.getStatus().getLabel(), null);
            date(row, 8, res.getTempStartDate(), s);
            date(row, 9, res.getTempEndDate(), s);
            text(row, 10, res.getTempNote(), null);
        }
    }

    private static void writeSummary(Sheet sheet, Styles s, String title, ContributionStatistics stats) {
        text(sheet.createRow(0), 0, "BÁO CÁO THU PHÍ CHUNG CƯ BLUEMOON", s.title);
        text(sheet.createRow(1), 0, title, null);
        Row exported = sheet.createRow(2);
        text(exported, 0, "Ngày xuất", null);
        date(exported, 1, LocalDate.now(), s);

        int r = 4;
        r = line(sheet, r, s, "Tổng số căn hộ", stats.totalApartments(), null);
        r = line(sheet, r, s, "Số hóa đơn bắt buộc và gửi xe", stats.totalBills(), null);
        r = line(sheet, r, s, "Hóa đơn đã đóng đủ", stats.paidBills(), null);
        r = line(sheet, r, s, "Hóa đơn chưa đóng đủ", stats.unpaidBills(), null);
        r = line(sheet, r, s, "Số căn hộ còn nợ", stats.unpaidApartments(), null);
        r = line(sheet, r, s, "Tổng phải thu (VNĐ)", stats.totalDue(), s.money);
        r = line(sheet, r, s, "Đã nộp, bắt buộc và gửi xe (VNĐ)", stats.requiredCollected(), s.money);
        r = line(sheet, r, s, "Tổng còn nợ (VNĐ)", stats.totalOutstanding(), s.money);
        r = line(sheet, r, s, "Đóng góp tự nguyện (VNĐ)", stats.voluntaryCollected(), s.money);
        line(sheet, r, s, "Tổng đã thu (VNĐ)", stats.totalCollected(), s.money);
        sheet.setColumnWidth(0, 34 * 256);
        sheet.setColumnWidth(1, 22 * 256);
    }

    private static int line(Sheet sheet, int r, Styles s, String label, Number value, CellStyle style) {
        Row row = sheet.createRow(r);
        text(row, 0, label, s.bold);
        number(row, 1, value, style);
        return r + 1;
    }

    private static void writeBills(Sheet sheet, Styles s, List<Bill> bills) {
        header(sheet, s, BILL_HEADERS, BILL_WIDTHS, bills.size());
        BigDecimal due = BigDecimal.ZERO;
        BigDecimal paid = BigDecimal.ZERO;
        BigDecimal remaining = BigDecimal.ZERO;
        int r = 1;
        for (Bill bill : bills) {
            Row row = sheet.createRow(r);
            number(row, 0, r++, null);
            text(row, 1, bill.getFeePeriod().getFeeType().getName(), null);
            text(row, 2, bill.getFeePeriod().getName(), null);
            text(row, 3, bill.getApartment().getApartmentCode(), null);
            number(row, 4, bill.getApartment().getFloor(), null);
            text(row, 5, bill.getApartment().getOwnerName(), null);
            number(row, 6, bill.getQuantity(), null);
            number(row, 7, bill.getAmountDue() == null ? null : bill.getFeePeriod().getUnitPrice(), s.money);
            number(row, 8, bill.getAmountDue(), s.money);
            number(row, 9, bill.getAmountPaid(), s.money);
            number(row, 10, bill.getRemaining(), s.money);
            text(row, 11, bill.getStatus().getLabel(), bill.getStatus() == BillStatus.PAID ? s.green : s.red);
            text(row, 12, bill.getNote(), null);
            due = due.add(bill.getAmountDue() == null ? BigDecimal.ZERO : bill.getAmountDue());
            paid = paid.add(bill.getAmountPaid());
            remaining = remaining.add(bill.getRemaining());
        }
        Row total = sheet.createRow(r);
        text(total, 5, "TỔNG CỘNG", s.bold);
        number(total, 8, due, s.moneyBold);
        number(total, 9, paid, s.moneyBold);
        number(total, 10, remaining, s.moneyBold);
    }

    private static void writePayments(Sheet sheet, Styles s, List<Payment> payments) {
        header(sheet, s, PAYMENT_HEADERS, PAYMENT_WIDTHS, payments.size());
        int r = 1;
        for (Payment payment : payments) {
            Bill bill = payment.getBill();
            Row row = sheet.createRow(r);
            number(row, 0, r++, null);
            date(row, 1, payment.getPaymentDate(), s);
            text(row, 2, bill.getApartment().getApartmentCode(), null);
            text(row, 3, bill.getFeePeriod().getFeeType().getName(), null);
            text(row, 4, bill.getFeePeriod().getName(), null);
            number(row, 5, payment.getAmountPaid(), s.money);
            text(row, 6, payment.getCollector().getFullName() == null
                    ? payment.getCollector().getUsername() : payment.getCollector().getFullName(), null);
            text(row, 7, payment.getNote(), null);
        }
    }

    private static void header(Sheet sheet, Styles s, String[] headers, int[] widths, int rowCount) {
        Row row = sheet.createRow(0);
        for (int i = 0; i < headers.length; i++) {
            text(row, i, headers[i], s.header);
            sheet.setColumnWidth(i, widths[i] * 256);
        }
        sheet.createFreezePane(0, 1);
        sheet.setAutoFilter(new CellRangeAddress(0, rowCount, 0, headers.length - 1));
    }

    private static void text(Row row, int col, String value, CellStyle style) {
        Cell cell = row.createCell(col);
        cell.setCellValue(value == null ? "" : value);
        if (style != null) cell.setCellStyle(style);
    }

    private static void number(Row row, int col, Number value, CellStyle style) {
        if (value == null) return;
        Cell cell = row.createCell(col);
        cell.setCellValue(value.doubleValue());
        if (style != null) cell.setCellStyle(style);
    }

    private static void date(Row row, int col, LocalDate value, Styles s) {
        Cell cell = row.createCell(col);
        cell.setCellValue(value);
        cell.setCellStyle(s.date);
    }

    /** Gom các style dùng chung (mỗi workbook chỉ nên tạo ít style). */
    private static final class Styles {
        final CellStyle title, header, bold, money, moneyBold, date, green, red;

        Styles(Workbook wb) {
            DataFormat format = wb.createDataFormat();
            Font boldFont = font(wb, true, null);
            Font titleFont = font(wb, true, null);
            titleFont.setFontHeightInPoints((short) 14);

            title = style(wb, titleFont, null);
            bold = style(wb, boldFont, null);
            green = style(wb, font(wb, false, IndexedColors.GREEN), null);
            red = style(wb, font(wb, false, IndexedColors.RED), null);
            money = style(wb, null, format.getFormat("#,##0"));
            moneyBold = style(wb, boldFont, format.getFormat("#,##0"));
            date = style(wb, null, format.getFormat("dd/MM/yyyy"));
            header = style(wb, font(wb, true, IndexedColors.WHITE), null);
            header.setFillForegroundColor(IndexedColors.ROYAL_BLUE.getIndex());
            header.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            header.setAlignment(HorizontalAlignment.CENTER);
            header.setWrapText(true);
        }

        private static Font font(Workbook wb, boolean bold, IndexedColors color) {
            Font font = wb.createFont();
            font.setBold(bold);
            if (color != null) font.setColor(color.getIndex());
            return font;
        }

        private static CellStyle style(Workbook wb, Font font, Short dataFormat) {
            CellStyle style = wb.createCellStyle();
            if (font != null) style.setFont(font);
            if (dataFormat != null) style.setDataFormat(dataFormat);
            return style;
        }
    }
}
