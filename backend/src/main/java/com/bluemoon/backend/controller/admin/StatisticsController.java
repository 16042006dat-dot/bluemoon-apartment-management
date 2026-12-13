package com.bluemoon.backend.controller.admin;

import com.bluemoon.backend.dto.statistics.ContributionStatistics;
import com.bluemoon.backend.dto.statistics.StatisticsFilter;
import com.bluemoon.backend.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** [ADMIN, ACCOUNTANT] API thống kê thu phí. Lọc theo tháng, loại phí hoặc 1 đợt thu; bỏ trống = tất cả. */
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
    public ContributionStatistics contributions(StatisticsFilter filter) {
        return statisticsService.getContributions(filter);
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(StatisticsFilter filter) {
        StatisticsService.ExcelFile file = statisticsService.exportExcel(filter);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(file.fileName()).build().toString())
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(file.content());
    }
}
