package com.bluemoon.backend.controller.admin;

import com.bluemoon.backend.entity.FeePeriod;
import com.bluemoon.backend.service.FeeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * [ADMIN] API đợt thu (cần có để Admin chọn khi tạo phiếu thu hàng loạt).
 */
@RestController
@RequestMapping("/api/admin/fee-periods")
@RequiredArgsConstructor
public class FeePeriodController {

    private final FeeService feeService;

    @GetMapping
    public List<FeePeriod> getAll() {
        return feeService.findAllFeePeriods();
    }

    @PostMapping
    public ResponseEntity<FeePeriod> create(@RequestBody FeePeriod request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(feeService.createFeePeriod(request));
    }
}
