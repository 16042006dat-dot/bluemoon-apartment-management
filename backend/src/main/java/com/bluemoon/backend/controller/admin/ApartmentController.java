package com.bluemoon.backend.controller.admin;

import com.bluemoon.backend.dto.apartment.ApartmentCreateRequest;
import com.bluemoon.backend.dto.apartment.ApartmentDetail;
import com.bluemoon.backend.dto.apartment.ApartmentFilter;
import com.bluemoon.backend.dto.apartment.ApartmentSummary;
import com.bluemoon.backend.dto.apartment.ApartmentUpdateRequest;
import com.bluemoon.backend.service.ApartmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

/** [ADMIN] API quản lý căn hộ. Chi tiết căn hộ có kèm danh sách nhân khẩu. */
@RestController
@RequestMapping("/api/admin/apartments")
@RequiredArgsConstructor
public class ApartmentController {

    private final ApartmentService service;

    /** Danh sách, lọc bằng các tham số trong ApartmentFilter. */
    @GetMapping
    public List<ApartmentSummary> getAll(ApartmentFilter filter) {
        return service.findAll(filter);
    }

    @GetMapping("/{id}")
    public ApartmentDetail getDetail(@PathVariable Long id) {
        return service.getDetail(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApartmentDetail create(@Valid @RequestBody ApartmentCreateRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public ApartmentDetail update(@PathVariable Long id, @Valid @RequestBody ApartmentUpdateRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
