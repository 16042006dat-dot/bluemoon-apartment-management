package com.bluemoon.backend.controller;

import com.bluemoon.backend.entity.FeePeriod;
import com.bluemoon.backend.repository.FeePeriodRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * API đợt thu (cần có để Admin chọn khi tạo phiếu thu hàng loạt).
 */
@RestController
@RequestMapping("/api/fee-periods")
public class FeePeriodController {

    private final FeePeriodRepository feePeriodRepository;

    public FeePeriodController(FeePeriodRepository feePeriodRepository) {
        this.feePeriodRepository = feePeriodRepository;
    }

    @GetMapping
    public List<FeePeriod> getAll() {
        return feePeriodRepository.findAllByOrderByStartDateDesc();
    }

    @PostMapping
    public ResponseEntity<FeePeriod> create(@RequestBody FeePeriod request) {
        if (request.getName() == null || request.getName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tên đợt thu không được để trống");
        }
        if (request.getStartDate() == null || request.getEndDate() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cần có ngày bắt đầu và ngày kết thúc");
        }
        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ngày kết thúc phải sau ngày bắt đầu");
        }
        String name = request.getName().trim();
        if (feePeriodRepository.existsByName(name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Đợt thu đã tồn tại: " + name);
        }

        FeePeriod feePeriod = new FeePeriod();
        feePeriod.setName(name);
        feePeriod.setStartDate(request.getStartDate());
        feePeriod.setEndDate(request.getEndDate());
        feePeriod.setDescription(request.getDescription());
        return ResponseEntity.status(HttpStatus.CREATED).body(feePeriodRepository.save(feePeriod));
    }
}
