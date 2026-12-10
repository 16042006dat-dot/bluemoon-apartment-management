package com.bluemoon.backend.service;

import com.bluemoon.backend.entity.Apartment;
import com.bluemoon.backend.entity.Bill;
import com.bluemoon.backend.entity.FeePeriod;
import com.bluemoon.backend.entity.FeeType;
import com.bluemoon.backend.entity.Vehicle;
import com.bluemoon.backend.enums.VehicleType;
import com.bluemoon.backend.repository.ApartmentRepository;
import com.bluemoon.backend.repository.BillRepository;
import com.bluemoon.backend.repository.FeePeriodRepository;
import com.bluemoon.backend.repository.FeeTypeRepository;
import com.bluemoon.backend.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Cập nhật hóa đơn gửi xe khi thêm / đổi / xóa xe. Chỉ đụng tới đợt thu chưa kết thúc.
 *
 * Một quy tắc chung: số phải nộp = tiền của các xe đang gửi, nhưng KHÔNG thấp hơn số đã nộp. Từ đó:
 * - Chưa thanh toán: hóa đơn tăng / giảm theo xe (hết xe thì xóa hóa đơn).
 * - Đã thanh toán mà tiền tăng (xe máy lên ô tô): truy thu phần chênh lệch, hóa đơn thành PARTIAL.
 * - Đã thanh toán mà tiền giảm (ô tô xuống xe máy, xóa xe): không hoàn tiền, giữ nguyên và ghi chú lý do.
 *
 * Xe đổi loại sau khi đã nộp tiền thì vẫn tính trên hóa đơn cũ (vehicle.coveringBill) đến hết đợt,
 * nên hộ dân chỉ trả thêm phần chênh lệch và không bị tính lần nữa ở hóa đơn của loại xe mới.
 */
@Service
@RequiredArgsConstructor
public class VehicleBillingService {

    private final VehicleRepository vehicleRepository;
    private final ApartmentRepository apartmentRepository;
    private final FeeTypeRepository feeTypeRepository;
    private final FeePeriodRepository feePeriodRepository;
    private final BillRepository billRepository;
    private final SoftDeleteService softDeleteService;

    /** Thông tin tính phí của xe tại một thời điểm. */
    public record Charge(Long apartmentId, VehicleType type, boolean active, Long coveringBillId) {

        public static Charge of(Vehicle v) {
            return new Charge(v.getApartment().getId(), v.getVehicleType(), v.getActive(),
                    v.getCoveringBill() == null ? null : v.getCoveringBill().getId());
        }

        boolean chargedTo(Long apartment) {
            return active && apartmentId.equals(apartment);
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void onCreated(Vehicle vehicle) {
        sync(null, vehicle, vehicle.getLicensePlate());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void onUpdated(Charge before, Vehicle vehicle) {
        sync(before, vehicle, vehicle.getLicensePlate());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void onDeleted(Charge before, String licensePlate) {
        sync(before, null, licensePlate);
    }

    /**
     * Tính lại hóa đơn gửi xe sắp khôi phục theo số xe hiện tại, vì xe có thể đã thay đổi trong lúc hóa đơn bị xóa.
     * Trả về false nếu căn hộ không còn xe phải tính phí trong đợt. Loại phí khác và đợt đã kết thúc thì giữ nguyên.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean recalculateForRestore(Bill bill) {
        FeePeriod period = bill.getFeePeriod();
        VehicleType type = period.getFeeType().getVehicleType();
        if (type == null || period.getEndDate().isBefore(LocalDate.now())) {
            return true;
        }
        long count = vehicleRepository.countBillable(bill.getApartment().getId(), type, period.getStartDate(), period.getEndDate());
        if (count == 0) {
            return false;
        }
        bill.setQuantity(BigDecimal.valueOf(count));
        bill.setAmountDue(period.getUnitPrice().multiply(BigDecimal.valueOf(count)));
        bill.setStatus(BillService.statusOf(bill));
        return true;
    }

    private void sync(Charge before, Vehicle vehicle, String plate) {
        Charge after = vehicle == null ? null : Charge.of(vehicle);
        boolean wasCharged = before != null && before.active();
        boolean isCharged = after != null && after.active();
        boolean sameApartment = before != null && after != null && before.apartmentId().equals(after.apartmentId());
        boolean sameType = before != null && after != null && before.type() == after.type();
        if ((!wasCharged && !isCharged) || (wasCharged && isCharged && sameApartment && sameType)) {
            return;
        }

        List<FeePeriod> periods = feePeriodRepository.findVehiclePeriodsEndingFrom(LocalDate.now());
        if (before != null && after != null && !sameApartment) {
            vehicle.setCoveringBill(null);
        } else if (wasCharged && isCharged && !sameType) {
            coverByPaidBill(vehicle, before.type(), periods);
        }
        vehicleRepository.flush();

        Set<Long> apartmentIds = new LinkedHashSet<>();
        if (wasCharged) apartmentIds.add(before.apartmentId());
        if (isCharged) apartmentIds.add(after.apartmentId());
        String reason = reason(before, after, sameApartment, plate);
        for (Long apartmentId : apartmentIds) {
            for (FeePeriod period : periods) {
                updateBill(period, apartmentId, before, after, reason);
            }
        }
    }

    /** Đổi loại xe khi đợt này đã nộp tiền: xe tiếp tục được tính trên hóa đơn đã nộp đó. */
    private void coverByPaidBill(Vehicle vehicle, VehicleType oldType, List<FeePeriod> periods) {
        Bill current = vehicle.getCoveringBill();
        if (current != null && !current.getFeePeriod().getEndDate().isBefore(LocalDate.now())) {
            return;
        }
        Bill paidBill = periods.stream()
                .filter(p -> p.getFeeType().getVehicleType() == oldType && !p.getStartDate().isAfter(LocalDate.now()))
                .map(p -> billRepository.findForUpdate(p.getId(), vehicle.getApartment().getId()).orElse(null))
                .filter(b -> b != null && b.getAmountPaid().signum() > 0)
                .findFirst().orElse(null);
        vehicle.setCoveringBill(paidBill);
    }

    private void updateBill(FeePeriod period, Long apartmentId, Charge before, Charge after, String reason) {
        VehicleType type = period.getFeeType().getVehicleType();
        Bill bill = billRepository.findForUpdate(period.getId(), apartmentId).orElse(null);
        long count = vehicleRepository.countBillable(apartmentId, type, period.getStartDate(), period.getEndDate());

        if (bill == null) {
            if (count > 0 && after != null && after.chargedTo(apartmentId) && after.type() == type) {
                createBill(period, apartmentRepository.getReferenceById(apartmentId), count, reason);
            }
            return;
        }

        BigDecimal target = period.getUnitPrice().multiply(BigDecimal.valueOf(count));
        for (Vehicle covered : vehicleRepository.findByCoveringBillIdAndActiveTrueAndDeletedAtIsNull(bill.getId())) {
            target = target.add(priceOf(covered.getVehicleType(), period));
            count++;
        }

        int change = target.compareTo(bill.getAmountDue());
        if (change == 0) {
            return;
        }
        BigDecimal paid = bill.getAmountPaid();
        if (change > 0) {
            BigDecimal extra = target.subtract(bill.getAmountDue());
            bill.addNote(reason + (paid.signum() > 0 ? ", truy thu " : ", cộng thêm ") + money(extra));
        } else if (paid.signum() == 0) {
            if (count == 0) {
                bill.addNote(reason + ", không còn xe nên xóa hóa đơn");
                softDeleteService.deleteBill(bill);
                return;
            }
            bill.addNote(reason + ", giảm " + money(bill.getAmountDue().subtract(target)));
        } else {
            boolean related = before != null && before.chargedTo(apartmentId)
                    && (before.type() == type || Objects.equals(before.coveringBillId(), bill.getId()));
            if (related) {
                bill.addNote(reason + ", không hoàn tiền đã nộp");
            }
            if (paid.compareTo(bill.getAmountDue()) >= 0) {
                return; // đã nộp đủ: giữ nguyên giá trị hóa đơn
            }
            target = target.max(paid);
        }
        bill.setQuantity(BigDecimal.valueOf(count));
        bill.setAmountDue(target);
        bill.setStatus(BillService.statusOf(bill));
    }

    private void createBill(FeePeriod period, Apartment apartment, long count, String reason) {
        Bill bill = new Bill();
        bill.setApartment(apartment);
        bill.setFeePeriod(period);
        bill.setQuantity(BigDecimal.valueOf(count));
        bill.setAmountDue(period.getUnitPrice().multiply(BigDecimal.valueOf(count)));
        bill.setStatus(BillService.statusOf(bill));
        bill.addNote(reason);
        billRepository.save(bill);
    }

    /** Đơn giá của loại xe trong cùng kỳ; kỳ đó chưa có đợt thu loại xe này thì lấy đơn giá ở danh mục. */
    private BigDecimal priceOf(VehicleType type, FeePeriod period) {
        if (period.getFeeType().getVehicleType() == type) {
            return period.getUnitPrice();
        }
        return feePeriodRepository.findOverlapping(type, period.getStartDate(), period.getEndDate()).stream()
                .findFirst().map(FeePeriod::getUnitPrice)
                .or(() -> feeTypeRepository.findFirstByVehicleTypeOrderByIdAsc(type).map(FeeType::getUnitPrice))
                .orElse(BigDecimal.ZERO);
    }

    private static String reason(Charge before, Charge after, boolean sameApartment, String plate) {
        boolean wasCharged = before != null && before.active();
        boolean isCharged = after != null && after.active();
        if (after == null) return "Xóa xe " + plate;
        if (!wasCharged) return "Thêm xe " + plate + " (" + label(after.type()) + ")";
        if (!isCharged) return "Ngừng gửi xe " + plate;
        if (!sameApartment) return "Chuyển xe " + plate + " sang căn hộ khác";
        return "Đổi xe " + plate + " từ " + label(before.type()) + " sang " + label(after.type());
    }

    private static String label(VehicleType type) {
        return type.getLabel().toLowerCase(Locale.ROOT);
    }

    /** 1130000 -> "1.130.000đ" */
    static String money(BigDecimal amount) {
        return String.format(Locale.GERMANY, "%,.0fđ", amount);
    }
}
