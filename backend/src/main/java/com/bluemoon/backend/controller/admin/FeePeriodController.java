package com.bluemoon.backend.controller.admin;

import com.bluemoon.backend.dto.fee.*;
import com.bluemoon.backend.service.FeeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

/** [ADMIN, ACCOUNTANT] API đợt thu. Tạo đợt thu sẽ tự sinh hóa đơn cho các căn hộ. */
@RestController
@RequestMapping("/api/admin/fee-periods")
@RequiredArgsConstructor
public class FeePeriodController {

    private final FeeService feeService;

    @GetMapping
    public List<FeePeriodSummary> getAll(FeePeriodFilter filter) {
        return feeService.findFeePeriods(filter);
    }

    @GetMapping("/{id}")
    public FeePeriodDetail getDetail(@PathVariable Long id) {
        return feeService.getFeePeriod(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FeePeriodDetail create(@Valid @RequestBody FeePeriodCreateRequest request) {
        return feeService.createFeePeriod(request);
    }

    @PutMapping("/{id}")
    public FeePeriodDetail update(@PathVariable Long id, @Valid @RequestBody FeePeriodUpdateRequest request) {
        return feeService.updateFeePeriod(id, request);
    }

    /** Tạo thêm hóa đơn cho căn hộ chưa có trong đợt thu (căn hộ mới, xe mới gửi). */
    @PostMapping("/{id}/bills")
    public FeePeriodDetail generateMissingBills(@PathVariable Long id) {
        return feeService.generateMissingBills(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        feeService.deleteFeePeriod(id);
    }

    /** Khôi phục đợt thu đã xóa cùng các hóa đơn của nó. Xem danh sách đã xóa: GET ?deleted=true */
    @PostMapping("/{id}/restore")
    public FeePeriodDetail restore(@PathVariable Long id) {
        return feeService.restoreFeePeriod(id);
    }
}
