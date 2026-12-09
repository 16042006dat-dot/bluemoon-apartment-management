package com.bluemoon.backend.controller.admin;

import com.bluemoon.backend.dto.ResidentRequest;
import com.bluemoon.backend.entity.Resident;
import com.bluemoon.backend.enums.ResidentStatus;
import com.bluemoon.backend.service.ResidentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * [ADMIN] API quản lý nhân khẩu: chủ hộ, thành viên, tạm trú, tạm vắng.
 */
@RestController
@RequestMapping("/api/admin/residents")
@RequiredArgsConstructor
public class ResidentManagementController {

    private final ResidentService residentService;

    /** GET /api/admin/residents?apartmentId=5&status=TEMP_AWAY (cả 2 tham số đều không bắt buộc) */
    @GetMapping
    public List<Resident> getAll(@RequestParam(required = false) Long apartmentId,
                                 @RequestParam(required = false) ResidentStatus status) {
        return residentService.findAll(apartmentId, status);
    }

    @GetMapping("/{id}")
    public Resident getById(@PathVariable Long id) {
        return residentService.findById(id);
    }

    @PostMapping
    public ResponseEntity<Resident> create(@Valid @RequestBody ResidentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(residentService.create(request));
    }

    @PutMapping("/{id}")
    public Resident update(@PathVariable Long id, @Valid @RequestBody ResidentRequest request) {
        return residentService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        residentService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
