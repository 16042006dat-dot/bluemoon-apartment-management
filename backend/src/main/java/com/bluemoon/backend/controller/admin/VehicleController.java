package com.bluemoon.backend.controller.admin;

import com.bluemoon.backend.dto.VehicleRequest;
import com.bluemoon.backend.entity.Vehicle;
import com.bluemoon.backend.service.VehicleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * [ADMIN] API quản lý xe gửi (v2.0 - phí gửi xe).
 */
@RestController
@RequestMapping("/api/admin/vehicles")
@RequiredArgsConstructor
public class VehicleController {

    private final VehicleService vehicleService;

    /** GET /api/admin/vehicles?apartmentId=5 (bỏ apartmentId để lấy tất cả) */
    @GetMapping
    public List<Vehicle> getAll(@RequestParam(required = false) Long apartmentId) {
        return vehicleService.findAll(apartmentId);
    }

    /** GET /api/admin/vehicles/fee?apartmentId=5 -> số xe máy, ô tô và tổng phí gửi xe / tháng */
    @GetMapping("/fee")
    public VehicleService.VehicleFeeSummary getFee(@RequestParam Long apartmentId) {
        return vehicleService.getFeeSummary(apartmentId);
    }

    @PostMapping
    public ResponseEntity<Vehicle> create(@Valid @RequestBody VehicleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(vehicleService.create(request));
    }

    @PutMapping("/{id}")
    public Vehicle update(@PathVariable Long id, @Valid @RequestBody VehicleRequest request) {
        return vehicleService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        vehicleService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
