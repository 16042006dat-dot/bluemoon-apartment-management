package com.bluemoon.backend.controller;

import com.bluemoon.backend.entity.FeeType;
import com.bluemoon.backend.repository.FeeTypeRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/**
 * API loại phí (cần có để Admin chọn khi tạo phiếu thu hàng loạt).
 */
@RestController
@RequestMapping("/api/fee-types")
public class FeeTypeController {

    private static final Set<String> VALID_METHODS = Set.of("PER_M2", "FIXED", "VOLUNTARY");

    private final FeeTypeRepository feeTypeRepository;

    public FeeTypeController(FeeTypeRepository feeTypeRepository) {
        this.feeTypeRepository = feeTypeRepository;
    }

    @GetMapping
    public List<FeeType> getAll() {
        return feeTypeRepository.findAll();
    }

    @PostMapping
    public ResponseEntity<FeeType> create(@RequestBody FeeType request) {
        if (request.getName() == null || request.getName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tên loại phí không được để trống");
        }
        String name = request.getName().trim();
        if (feeTypeRepository.existsByName(name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Loại phí đã tồn tại: " + name);
        }
        String method = request.getCalculationMethod() == null ? "PER_M2" : request.getCalculationMethod();
        if (!VALID_METHODS.contains(method)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cách tính phải là PER_M2, FIXED hoặc VOLUNTARY");
        }
        BigDecimal unitPrice = request.getUnitPrice() == null ? BigDecimal.ZERO : request.getUnitPrice();
        if (unitPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Đơn giá không được âm");
        }

        FeeType feeType = new FeeType();
        feeType.setName(name);
        feeType.setDescription(request.getDescription());
        feeType.setUnitPrice(unitPrice);
        feeType.setCalculationMethod(method);
        feeType.setMandatory(!"VOLUNTARY".equals(method));
        return ResponseEntity.status(HttpStatus.CREATED).body(feeTypeRepository.save(feeType));
    }
}
