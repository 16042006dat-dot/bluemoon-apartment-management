package com.bluemoon.backend.controller.admin;

import com.bluemoon.backend.entity.Apartment;
import com.bluemoon.backend.service.ApartmentService;
import com.bluemoon.backend.validation.OnCreate;
import jakarta.validation.Valid;
import jakarta.validation.groups.Default;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * [ADMIN] API quản lý căn hộ: xem, thêm, sửa, xóa.
 */
@RestController
@RequestMapping("/api/admin/apartments")
@RequiredArgsConstructor
public class ApartmentController {

    private final ApartmentService apartmentService;

    /** Lấy danh sách căn hộ, có thể lọc theo tầng: GET /api/admin/apartments?floor=12 */
    @GetMapping
    public List<Apartment> getAll(@RequestParam(required = false) Integer floor) {
        return apartmentService.findAll(floor);
    }

    @GetMapping("/{id}")
    public Apartment getById(@PathVariable Long id) {
        return apartmentService.findById(id);
    }

    @PostMapping
    public ResponseEntity<Apartment> create(
            @Validated({OnCreate.class, Default.class}) @RequestBody Apartment request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(apartmentService.create(request));
    }

    @PutMapping("/{id}")
    public Apartment update(@PathVariable Long id, @Valid @RequestBody Apartment request) {
        return apartmentService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        apartmentService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
