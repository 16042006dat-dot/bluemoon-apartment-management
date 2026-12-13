package com.bluemoon.backend.controller.admin;

import com.bluemoon.backend.dto.vehicle.VehicleCreateRequest;
import com.bluemoon.backend.dto.vehicle.VehicleDetail;
import com.bluemoon.backend.dto.vehicle.VehicleFilter;
import com.bluemoon.backend.dto.vehicle.VehicleSummary;
import com.bluemoon.backend.dto.vehicle.VehicleUpdateRequest;
import com.bluemoon.backend.service.VehicleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

/** [ADMIN] API quản lý xe gửi. */
@RestController
@RequestMapping("/api/admin/vehicles")
@RequiredArgsConstructor
public class VehicleController {

    private final VehicleService service;

    /** Danh sách, lọc bằng các tham số trong VehicleFilter. */
    @GetMapping
    public List<VehicleSummary> getAll(VehicleFilter filter) {
        return service.findAll(filter);
    }

    /** Xuất danh sách phương tiện ra file Excel (.xlsx). */
    @GetMapping("/export")
    public ResponseEntity<byte[]> export(VehicleFilter filter) {
        byte[] bytes = service.exportExcel(filter);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.setContentDisposition(ContentDisposition.attachment().filename("danh-sach-phuong-tien.xlsx").build());
        return new ResponseEntity<>(bytes, headers, HttpStatus.OK);
    }

    @GetMapping("/{id}")
    public VehicleDetail getDetail(@PathVariable Long id) {
        return service.getDetail(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VehicleDetail create(@Valid @RequestBody VehicleCreateRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public VehicleDetail update(@PathVariable Long id, @Valid @RequestBody VehicleUpdateRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    /** Khôi phục xe đã xóa. Xem danh sách đã xóa: GET ?deleted=true */
    @PostMapping("/{id}/restore")
    public VehicleDetail restore(@PathVariable Long id) {
        return service.restore(id);
    }
}
