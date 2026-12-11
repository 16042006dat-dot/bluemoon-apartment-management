package com.bluemoon.backend.controller.admin;

import com.bluemoon.backend.dto.bill.BillAmountUpdateRequest;
import com.bluemoon.backend.dto.bill.BillDetail;
import com.bluemoon.backend.dto.bill.BillFilter;
import com.bluemoon.backend.dto.bill.BillSummary;
import com.bluemoon.backend.dto.bill.PaymentCreateRequest;
import com.bluemoon.backend.dto.bill.PaymentRefundRequest;
import com.bluemoon.backend.service.BillService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import java.util.List;

/** [ADMIN, ACCOUNTANT] API hóa đơn và thu tiền. */
@RestController
@RequestMapping("/api/admin/bills")
@RequiredArgsConstructor
public class BillController {

    private final BillService billService;

    /** GET /api/admin/bills?feePeriodId=1&status=UNPAID */
    @GetMapping
    public List<BillSummary> getAll(BillFilter filter) {
        return billService.findAll(filter);
    }

    /** Hóa đơn kèm lịch sử thanh toán. */
    @GetMapping("/{id}")
    public BillDetail getDetail(@PathVariable Long id) {
        return billService.getDetail(id);
    }

    /** Xác nhận thu tiền; người thu là tài khoản đang đăng nhập. */
    @PostMapping("/{id}/payments")
    @ResponseStatus(HttpStatus.CREATED)
    public BillDetail addPayment(@PathVariable Long id, @Valid @RequestBody PaymentCreateRequest request,
                                 Authentication authentication) {
        return billService.addPayment(id, request, authentication.getName());
    }

    /** Cập nhật số tiền phải nộp (dùng cho thu hộ Điện/Nước/Internet hoặc điều chỉnh hóa đơn). */
    @PutMapping("/{id}/amount")
    public BillDetail updateAmount(@PathVariable Long id, @Valid @RequestBody BillAmountUpdateRequest request,
                                   Authentication authentication) {
        return billService.updateAmount(id, request, authentication.getName());
    }

    /** Hoàn tiền / sửa khoản thu nhầm. */
    @PostMapping("/{id}/refunds")
    @ResponseStatus(HttpStatus.CREATED)
    public BillDetail refund(@PathVariable Long id, @Valid @RequestBody PaymentRefundRequest request,
                             Authentication authentication) {
        return billService.refund(id, request, authentication.getName());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        billService.delete(id);
    }

    /** Khôi phục hóa đơn đã xóa. Xem danh sách đã xóa: GET ?deleted=true */
    @PostMapping("/{id}/restore")
    public BillDetail restore(@PathVariable Long id) {
        return billService.restore(id);
    }
}
