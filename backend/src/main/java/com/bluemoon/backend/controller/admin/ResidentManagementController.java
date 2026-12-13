package com.bluemoon.backend.controller.admin;

import com.bluemoon.backend.dto.resident.ResidentCreateRequest;
import com.bluemoon.backend.dto.resident.ResidentDetail;
import com.bluemoon.backend.dto.resident.ResidentFilter;
import com.bluemoon.backend.dto.resident.ResidentSummary;
import com.bluemoon.backend.dto.resident.ResidentUpdateRequest;
import com.bluemoon.backend.enums.ResidentStatus;
import com.bluemoon.backend.service.ResidentService;
import com.bluemoon.backend.service.StatisticsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

/** [ADMIN] API quản lý nhân khẩu; mỗi thay đổi tự cập nhật số nhân khẩu của căn hộ. */
@RestController
@RequestMapping("/api/admin/residents")
@RequiredArgsConstructor
public class ResidentManagementController {

    private final ResidentService service;

    /** Danh sách, lọc bằng các tham số trong ResidentFilter. */
    @GetMapping
    public List<ResidentSummary> getAll(ResidentFilter filter) {
        return service.findAll(filter);
    }

    /** GET /api/admin/residents/export?apartmentId=5&status=TEMP_AWAY -> tải file Excel báo cáo nhân khẩu (US04). */
    @GetMapping("/export")
    public ResponseEntity<byte[]> exportExcel(@RequestParam(required = false) Long apartmentId,
                                              @RequestParam(required = false) ResidentStatus status) {
        StatisticsService.ExcelFile file = service.exportExcel(apartmentId, status);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.setContentDisposition(ContentDisposition.attachment().filename(file.fileName()).build());
        return ResponseEntity.ok().headers(headers).body(file.content());
    }

    @GetMapping("/{id}")
    public ResidentDetail getDetail(@PathVariable Long id) {
        return service.getDetail(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResidentDetail create(@Valid @RequestBody ResidentCreateRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public ResidentDetail update(@PathVariable Long id, @Valid @RequestBody ResidentUpdateRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
