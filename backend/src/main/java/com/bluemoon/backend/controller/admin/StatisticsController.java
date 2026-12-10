package com.bluemoon.backend.controller.admin;

import com.bluemoon.backend.dto.statistics.ContributionStatistics;
import com.bluemoon.backend.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** [ADMIN, ACCOUNTANT] API thống kê thu phí. Bỏ trống feePeriodId = tất cả đợt thu. */
@RestController
@RequestMapping("/api/admin/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final StatisticsService statisticsService;

    /** Tổng quan KPI (căn hộ, nhân khẩu, phương tiện, thu phí) cho Dashboard. */
    @GetMapping("/dashboard")
    public StatisticsService.DashboardSummary dashboard() {
        return statisticsService.getDashboard();
    }

    /** Tổng thu theo đợt, tỷ lệ đóng góp, danh sách hộ chưa nộp. */
    @GetMapping("/contributions")
    public ContributionStatistics contributions(@RequestParam(required = false) Long feePeriodId) {
        return statisticsService.getContributions(feePeriodId);
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) Long feePeriodId) {
        StatisticsService.ExcelFile file = statisticsService.exportExcel(feePeriodId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(file.fileName()).build().toString())
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(file.content());
    }
}
