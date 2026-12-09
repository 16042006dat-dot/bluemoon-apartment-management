package com.bluemoon.backend.controller;

import com.bluemoon.backend.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * API thống kê thu phí.
 */
@RestController
@RequestMapping("/api/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final StatisticsService statisticsService;

    /**
     * GET /api/statistics/summary            -> tất cả đợt thu
     * GET /api/statistics/summary?periodId=1 -> 1 đợt thu
     */
    @GetMapping("/summary")
    public StatisticsService.Summary summary(@RequestParam(required = false) Long periodId) {
        return statisticsService.getSummary(periodId);
    }
}
