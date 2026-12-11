package com.bluemoon.backend.service;

import com.bluemoon.backend.entity.Bill;
import com.bluemoon.backend.entity.SoftDeletable;
import com.bluemoon.backend.entity.User;
import com.bluemoon.backend.repository.UserRepository;
import com.bluemoon.backend.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** Xóa mềm: ghi lại người xóa (tài khoản đang đăng nhập) và thời điểm xóa. */
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class SoftDeleteService {

    private final UserRepository userRepository;
    private final VehicleRepository vehicleRepository;

    public void delete(SoftDeletable entity) {
        entity.markDeleted(currentUser(), now());
    }

    public void deleteBill(Bill bill) {
        deleteBills(List.of(bill), currentUser(), now());
    }

    /** Xóa đợt thu cùng các hóa đơn với CÙNG một thời điểm, nhờ đó biết hóa đơn nào cần khôi phục theo. */
    public void deleteWithBills(SoftDeletable period, List<Bill> bills) {
        User user = currentUser();
        LocalDateTime now = now();
        deleteBills(bills, user, now);
        period.markDeleted(user, now);
    }

    /** Gỡ liên kết xe -> hóa đơn trước rồi mới xóa, để xe được tính phí lại theo đúng loại. */
    private void deleteBills(List<Bill> bills, User user, LocalDateTime at) {
        if (bills.isEmpty()) {
            return;
        }
        vehicleRepository.findByCoveringBillIdIn(bills.stream().map(Bill::getId).toList())
                .forEach(v -> v.setCoveringBill(null));
        bills.forEach(b -> b.markDeleted(user, at));
    }

    private User currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth == null ? null : userRepository.findByUsername(auth.getName()).orElse(null);
    }

    /** Cột DATETIME chỉ lưu tới giây. */
    private static LocalDateTime now() {
        return LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
    }
}
