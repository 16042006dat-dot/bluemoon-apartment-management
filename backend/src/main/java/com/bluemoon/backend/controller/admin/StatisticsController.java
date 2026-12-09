package com.bluemoon.backend.controller.admin;

import com.bluemoon.backend.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * [ADMIN] API thống kê thu phí.
 */
@RestController
@RequestMapping("/api/admin/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final StatisticsService statisticsService;

    /**
     * GET /api/admin/statistics/summary            -> tất cả đợt thu
     * GET /api/admin/statistics/summary?periodId=1 -> 1 đợt thu
     */
    @GetMapping("/summary")
    public StatisticsService.Summary summary(@RequestParam(required = false) Long periodId) {
        return statisticsService.getSummary(periodId);
    }

    /**
     * GET /api/admin/statistics/export            -> file Excel tất cả đợt thu
     * GET /api/admin/statistics/export?periodId=1 -> file Excel 1 đợt thu
     */
    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) Long periodId) {
        StatisticsService.ExcelFile file = statisticsService.exportExcel(periodId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(file.fileName()).build().toString())
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(file.content());
    }
}
