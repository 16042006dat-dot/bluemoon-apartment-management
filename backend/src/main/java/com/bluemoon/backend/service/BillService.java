package com.bluemoon.backend.service;

import com.bluemoon.backend.dto.bill.BillAmountUpdateRequest;
import com.bluemoon.backend.dto.bill.BillDetail;
import com.bluemoon.backend.dto.bill.BillFilter;
import com.bluemoon.backend.dto.bill.BillSummary;
import com.bluemoon.backend.dto.bill.PaymentCreateRequest;
import com.bluemoon.backend.dto.bill.PaymentRefundRequest;
import com.bluemoon.backend.entity.Apartment;
import com.bluemoon.backend.entity.Bill;
import com.bluemoon.backend.entity.FeePeriod;
import com.bluemoon.backend.entity.FeeType;
import com.bluemoon.backend.entity.Payment;
import com.bluemoon.backend.entity.User;
import com.bluemoon.backend.enums.ApartmentStatus;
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
import org.springframework.web.multipart.MultipartFile;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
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
    private final SoftDeleteService softDeleteService;
    private final VehicleBillingService vehicleBillingService;
    private final FileStorageService fileStorageService;
    private final BillMapper mapper;
    private final ActivityLogService activityLogService;

    @Transactional(readOnly = true)
    public List<BillSummary> findAll(BillFilter filter) {
        List<Bill> bills = filter.onlyDeleted()
                ? billRepository.findDeleted(filter.feePeriodId(), filter.apartmentId())
                : billRepository.search(filter.feePeriodId(), filter.apartmentId(), filter.status());
        return bills.stream().map(mapper::toSummary).toList();
    }

    /** Xem được cả hóa đơn đã xóa, để tra lại lịch sử thu tiền. */
    @Transactional(readOnly = true)
    public BillDetail getDetail(Long id) {
        Bill bill = billRepository.findById(id).orElseThrow(() -> notFound(id));
        return mapper.toDetail(bill, paymentRepository.findByBill(id));
    }

    /**
     * Tạo hóa đơn cho mọi căn hộ đang có chủ (OCCUPIED) chưa có hóa đơn trong đợt thu.
     * Căn hộ trống / chưa có chủ sẽ không tạo hóa đơn. Phí gửi xe chỉ tạo cho căn hộ đang gửi loại xe đó.
     */
    @Transactional
    public int generateBills(FeePeriod period) {
        FeeType feeType = period.getFeeType();
        Set<Long> billed = billRepository.findApartmentIdsByPeriod(period.getId());
        Map<Long, Long> vehicleCounts = feeType.getVehicleType() == null ? Map.of()
                : vehicleRepository.countBillableByApartment(feeType.getVehicleType(), period.getStartDate(), period.getEndDate()).stream()
                .collect(Collectors.toMap(c -> c.getApartmentId(), c -> c.getTotal()));

        List<Bill> bills = new ArrayList<>();
        for (Apartment apartment : apartmentRepository.findAll()) {
            boolean hasOwner = apartment.getStatus() == ApartmentStatus.OCCUPIED
                    && apartment.getOwnerName() != null
                    && !apartment.getOwnerName().isBlank();
            long vehicles = vehicleCounts.getOrDefault(apartment.getId(), 0L);
            if (!hasOwner || billed.contains(apartment.getId()) || (feeType.getVehicleType() != null && vehicles == 0)) {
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

    /** Ghi nhận 1 lần nộp tiền; khoản bắt buộc không được vượt quá số tiền còn thiếu. */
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
                        + VehicleBillingService.money(bill.getRemaining()) + ")");
            }
        }
        savePayment(bill, amount, request.paymentDate() == null ? LocalDate.now() : request.paymentDate(),
                collectorUsername, SearchUtil.trimToNull(request.note()));
        return getDetail(billId);
    }

    /** Cập nhật số tiền phải nộp cho từng hóa đơn (dùng cho thu hộ Điện/Nước/Internet hoặc điều chỉnh). */
    @Transactional
    public BillDetail updateAmount(Long billId, BillAmountUpdateRequest request, String actorUsername) {
        Bill bill = billRepository.findForUpdate(billId).orElseThrow(() -> notFound(billId));
        BigDecimal newDue = request.amountDue().setScale(2, RoundingMode.HALF_UP);
        if (newDue.compareTo(bill.getAmountPaid()) < 0) {
            throw new BadRequestException("Số tiền phải nộp không thể nhỏ hơn số hộ dân đã đóng ("
                    + VehicleBillingService.money(bill.getAmountPaid()) + ")");
        }
        if (request.quantity() != null) {
            bill.setQuantity(request.quantity().setScale(2, RoundingMode.HALF_UP));
        }
        bill.setAmountDue(newDue);
        String note = SearchUtil.trimToNull(request.note());
        if (note != null) {
            bill.setNote(note);
        }
        bill.setStatus(statusOf(bill));
        activityLogService.recordForUser(actorUsername, "UPDATE", "PAYMENT",
                "Cập nhật số tiền hóa đơn căn hộ " + bill.getApartment().getApartmentCode()
                        + " (" + bill.getFeePeriod().getName() + "): " + VehicleBillingService.money(newDue));
        return getDetail(billId);
    }

    /** Lưu ảnh chứng từ chuyển khoản vào thư mục image/payment-proofs và cập nhật đường dẫn vào hóa đơn. */
    @Transactional
    public BillSummary uploadPaymentProof(Long billId, Long apartmentId, String username, MultipartFile file, String rawNote) {
        Bill bill = billRepository.findForUpdate(billId).orElseThrow(() -> notFound(billId));
        if (!apartmentId.equals(bill.getApartment().getId())) {
            throw notFound(billId);
        }
        if (bill.getStatus() == BillStatus.PAID) {
            throw new ConflictException("Hóa đơn này đã được xác nhận thanh toán đủ");
        }
        String oldProof = bill.getPaymentProofUrl();
        String newUrl = fileStorageService.storeImage(file, FileStorageService.PAYMENT_PROOFS_FOLDER, "bill_" + billId);
        bill.setPaymentProofUrl(newUrl);
        bill.setPaymentProofUploadedAt(LocalDateTime.now());
        String extraNote = SearchUtil.trimToNull(rawNote);
        bill.addNote(extraNote != null ? "Cư dân gửi ảnh CK: " + extraNote : "Cư dân đã gửi ảnh chứng từ chuyển khoản");
        billRepository.save(bill);
        fileStorageService.deleteIfLocal(oldProof);
        activityLogService.recordForUser(username, "UPLOAD_PROOF", "PAYMENT",
                "Cư dân căn hộ " + bill.getApartment().getApartmentCode()
                        + " gửi ảnh chuyển khoản (" + bill.getFeePeriod().getName() + ")");
        return mapper.toSummary(bill);
    }

    /** Hoàn tiền: ghi thêm 1 dòng thanh toán âm, giữ nguyên các lần nộp cũ. */
    @Transactional
    public BillDetail refund(Long billId, PaymentRefundRequest request, String collectorUsername) {
        Bill bill = billRepository.findForUpdate(billId).orElseThrow(() -> notFound(billId));
        BigDecimal amount = request.amount().setScale(2, RoundingMode.HALF_UP);
        if (amount.compareTo(bill.getAmountPaid()) > 0) {
            throw new BadRequestException("Số tiền hoàn vượt quá số đã nộp ("
                    + VehicleBillingService.money(bill.getAmountPaid()) + ")");
        }
        String reason = request.reason().trim();
        savePayment(bill, amount.negate(), LocalDate.now(), collectorUsername, "Hoàn tiền: " + reason);
        bill.addNote("Hoàn tiền " + VehicleBillingService.money(amount) + ": " + reason);
        return getDetail(billId);
    }

    /** Xóa mềm 1 hóa đơn. Hóa đơn đang giữ tiền của hộ dân thì phải hoàn tiền trước. */
    @Transactional
    public void delete(Long id) {
        Bill bill = billRepository.findForUpdate(id).orElseThrow(() -> notFound(id));
        if (bill.getAmountPaid().signum() > 0) {
            throw new ConflictException("Không thể xóa hóa đơn đã nộp tiền. Nếu thu nhầm, hãy hoàn tiền trước");
        }
        softDeleteService.deleteBill(bill);
    }

    @Transactional
    public BillDetail restore(Long id) {
        Bill bill = billRepository.findById(id).filter(Bill::isDeleted)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy hóa đơn đã xóa id=" + id));
        String apartmentCode = bill.getApartment().getApartmentCode();
        if (bill.getFeePeriod().isDeleted()) {
            throw new ConflictException("Đợt thu của hóa đơn này đã bị xóa, hãy khôi phục đợt thu trước");
        }
        if (billRepository.existsByFeePeriodIdAndApartmentIdAndDeletedAtIsNull(
                bill.getFeePeriod().getId(), bill.getApartment().getId())) {
            throw new ConflictException("Căn hộ " + apartmentCode + " đã có hóa đơn khác trong đợt thu này");
        }
        if (!vehicleBillingService.recalculateForRestore(bill)) {
            throw new ConflictException("Căn hộ " + apartmentCode + " không còn xe phải tính phí trong đợt thu này");
        }
        bill.markRestored();
        return getDetail(id);
    }

    /** amount âm = hoàn tiền. */
    private void savePayment(Bill bill, BigDecimal amount, LocalDate date, String collectorUsername, String note) {
        User collector = userRepository.findByUsername(collectorUsername)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản: " + collectorUsername));
        Payment payment = new Payment();
        payment.setBill(bill);
        payment.setAmountPaid(amount);
        payment.setPaymentDate(date);
        payment.setCollector(collector);
        payment.setNote(note);
        paymentRepository.save(payment);

        bill.setAmountPaid(bill.getAmountPaid().add(amount));
        bill.setStatus(statusOf(bill));
        boolean isRefund = amount.signum() < 0;
        activityLogService.recordForUser(collectorUsername, isRefund ? "REFUND" : "PAY", "PAYMENT",
                (isRefund ? "Hoàn tiền " : "Thu ") + amount.abs().stripTrailingZeros().toPlainString()
                        + "đ - căn hộ " + bill.getApartment().getApartmentCode() + " (" + bill.getFeePeriod().getName() + ")");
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
        return new NotFoundException("Không tìm thấy hóa đơn id=" + id + " (có thể đã bị xóa)");
    }
}
