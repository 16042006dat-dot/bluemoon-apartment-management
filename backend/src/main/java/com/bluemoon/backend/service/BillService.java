package com.bluemoon.backend.service;

import com.bluemoon.backend.dto.bill.BillDetail;
import com.bluemoon.backend.dto.bill.BillFilter;
import com.bluemoon.backend.dto.bill.BillSummary;
import com.bluemoon.backend.dto.bill.PaymentCreateRequest;
import com.bluemoon.backend.entity.Apartment;
import com.bluemoon.backend.entity.Bill;
import com.bluemoon.backend.entity.FeePeriod;
import com.bluemoon.backend.entity.FeeType;
import com.bluemoon.backend.entity.Payment;
import com.bluemoon.backend.entity.User;
import com.bluemoon.backend.enums.BillStatus;
import com.bluemoon.backend.exception.BadRequestException;
import com.bluemoon.backend.exception.ConflictException;
import com.bluemoon.backend.exception.NotFoundException;
import com.bluemoon.backend.mapper.BillMapper;
import com.bluemoon.backend.repository.ApartmentRepository;
import com.bluemoon.backend.repository.BillRepository;
import com.bluemoon.backend.repository.PaymentRepository;
import com.bluemoon.backend.repository.UserRepository;
import com.bluemoon.backend.repository.VehicleRepository;
import com.bluemoon.backend.util.SearchUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Hóa đơn: tự sinh theo đợt thu và ghi nhận các lần nộp tiền. */
@Service
@RequiredArgsConstructor
public class BillService {

    private final BillRepository billRepository;
    private final PaymentRepository paymentRepository;
    private final ApartmentRepository apartmentRepository;
    private final VehicleRepository vehicleRepository;
    private final UserRepository userRepository;
    private final FeeCalculator feeCalculator;
    private final BillMapper mapper;
    private final ActivityLogService activityLogService;

    @Transactional(readOnly = true)
    public List<BillSummary> findAll(BillFilter filter) {
        return billRepository.search(filter.feePeriodId(), filter.apartmentId(), filter.status())
                .stream().map(mapper::toSummary).toList();
    }

    @Transactional(readOnly = true)
    public BillDetail getDetail(Long id) {
        Bill bill = billRepository.findById(id).orElseThrow(() -> notFound(id));
        return mapper.toDetail(bill, paymentRepository.findByBill(id));
    }

    /**
     * Tạo hóa đơn cho mọi căn hộ chưa có hóa đơn trong đợt thu.
     * Phí gửi xe: chỉ tạo cho căn hộ đang gửi loại xe đó. Trả về số hóa đơn đã tạo.
     */
    @Transactional
    public int generateBills(FeePeriod period) {
        FeeType feeType = period.getFeeType();
        Set<Long> billed = billRepository.findApartmentIdsByPeriod(period.getId());
        Map<Long, Long> vehicleCounts = feeType.getVehicleType() == null ? Map.of()
                : vehicleRepository.countActiveByApartment(feeType.getVehicleType()).stream()
                .collect(Collectors.toMap(c -> c.getApartmentId(), c -> c.getTotal()));

        List<Bill> bills = new ArrayList<>();
        for (Apartment apartment : apartmentRepository.findAll()) {
            long vehicles = vehicleCounts.getOrDefault(apartment.getId(), 0L);
            if (billed.contains(apartment.getId()) || (feeType.getVehicleType() != null && vehicles == 0)) {
                continue;
            }
            FeeCalculator.Result result = feeCalculator.calculate(apartment, feeType, period.getUnitPrice(), vehicles);
            Bill bill = new Bill();
            bill.setApartment(apartment);
            bill.setFeePeriod(period);
            bill.setQuantity(result.quantity());
            bill.setAmountDue(result.amountDue());
            bill.setStatus(statusOf(bill));
            bills.add(bill);
        }
        billRepository.saveAll(bills);
        if (!bills.isEmpty()) {
            activityLogService.record("GENERATE", "PAYMENT",
                    "Tạo " + bills.size() + " hóa đơn " + feeType.getName() + " (" + period.getName() + ")");
        }
        return bills.size();
    }

    /** Ghi nhận 1 lần nộp tiền; nộp đủ thì hóa đơn chuyển sang PAID, chưa đủ thì PARTIAL. */
    @Transactional
    public BillDetail addPayment(Long billId, PaymentCreateRequest request, String collectorUsername) {
        Bill bill = billRepository.findForUpdate(billId).orElseThrow(() -> notFound(billId));
        BigDecimal amount = request.amountPaid().setScale(2, RoundingMode.HALF_UP);
        if (bill.getAmountDue() != null) {
            if (bill.getStatus() == BillStatus.PAID) {
                throw new ConflictException("Hóa đơn này đã được thanh toán đủ");
            }
            if (amount.compareTo(bill.getRemaining()) > 0) {
                throw new BadRequestException("Số tiền nộp vượt quá số còn thiếu ("
                        + bill.getRemaining().stripTrailingZeros().toPlainString() + "đ)");
            }
        }
        User collector = userRepository.findByUsername(collectorUsername)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản: " + collectorUsername));

        Payment payment = new Payment();
        payment.setBill(bill);
        payment.setAmountPaid(amount);
        payment.setPaymentDate(request.paymentDate() == null ? LocalDate.now() : request.paymentDate());
        payment.setCollector(collector);
        payment.setNote(SearchUtil.trimToNull(request.note()));
        paymentRepository.save(payment);

        bill.setAmountPaid(bill.getAmountPaid().add(amount));
        bill.setStatus(statusOf(bill));
        activityLogService.recordForUser(collectorUsername, "PAY", "PAYMENT",
                "Thu " + amount.stripTrailingZeros().toPlainString() + "đ - căn hộ "
                        + bill.getApartment().getApartmentCode() + " (" + bill.getFeePeriod().getName() + ")");
        return getDetail(billId);
    }

    /** Khoản tự nguyện: nộp bao nhiêu cũng là PAID. */
    public static BillStatus statusOf(Bill bill) {
        boolean hasPaid = bill.getAmountPaid().signum() > 0;
        if (bill.getAmountDue() == null) {
            return hasPaid ? BillStatus.PAID : BillStatus.UNPAID;
        }
        if (bill.getRemaining().signum() == 0) {
            return BillStatus.PAID;
        }
        return hasPaid ? BillStatus.PARTIAL : BillStatus.UNPAID;
    }

    private static NotFoundException notFound(Long id) {
        return new NotFoundException("Không tìm thấy hóa đơn id=" + id);
    }
}
