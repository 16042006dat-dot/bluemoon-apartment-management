package com.bluemoon.backend.controller.admin;

import com.bluemoon.backend.entity.FeeType;
import com.bluemoon.backend.service.FeeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * [ADMIN] API loại phí (cần có để Admin chọn khi tạo phiếu thu hàng loạt).
 */
@RestController
@RequestMapping("/api/admin/fee-types")
@RequiredArgsConstructor
public class FeeTypeController {

    private final FeeService feeService;

    @GetMapping
    public List<FeeType> getAll() {
        return feeService.findAllFeeTypes();
    }

    @PostMapping
    public ResponseEntity<FeeType> create(@RequestBody FeeType request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(feeService.createFeeType(request));
    }
}
