package com.bluemoon.backend.controller.admin;

import com.bluemoon.backend.dto.fee.*;
import com.bluemoon.backend.service.FeeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

/** [ADMIN, ACCOUNTANT] API loại phí. */
@RestController
@RequestMapping("/api/admin/fee-types")
@RequiredArgsConstructor
public class FeeTypeController {

    private final FeeService feeService;

    @GetMapping
    public List<FeeTypeSummary> getAll(FeeTypeFilter filter) {
        return feeService.findFeeTypes(filter);
    }

    @GetMapping("/{id}")
    public FeeTypeDetail getDetail(@PathVariable Long id) {
        return feeService.getFeeType(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FeeTypeDetail create(@Valid @RequestBody FeeTypeCreateRequest request) {
        return feeService.createFeeType(request);
    }

    @PutMapping("/{id}")
    public FeeTypeDetail update(@PathVariable Long id, @Valid @RequestBody FeeTypeUpdateRequest request) {
        return feeService.updateFeeType(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        feeService.deleteFeeType(id);
    }
}
