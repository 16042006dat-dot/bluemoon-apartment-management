package com.bluemoon.backend.service;

import com.bluemoon.backend.dto.fee.*;
import com.bluemoon.backend.entity.FeePeriod;
import com.bluemoon.backend.entity.FeeType;
import com.bluemoon.backend.enums.CalculationMethod;
import com.bluemoon.backend.enums.FeePeriodStatus;
import com.bluemoon.backend.exception.BadRequestException;
import com.bluemoon.backend.exception.ConflictException;
import com.bluemoon.backend.exception.NotFoundException;
import com.bluemoon.backend.mapper.FeeMapper;
import com.bluemoon.backend.repository.BillRepository;
import com.bluemoon.backend.repository.BillRepository.PeriodTotals;
import com.bluemoon.backend.repository.FeePeriodRepository;
import com.bluemoon.backend.repository.FeeTypeRepository;
import com.bluemoon.backend.repository.PaymentRepository;
import com.bluemoon.backend.util.SearchUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Nghiệp vụ loại phí và đợt thu. */
@Service
@RequiredArgsConstructor
public class FeeService {

    private final FeeTypeRepository feeTypeRepository;
    private final FeePeriodRepository feePeriodRepository;
    private final BillRepository billRepository;
    private final PaymentRepository paymentRepository;
    private final BillService billService;
    private final FeeMapper mapper;

    // ----------------------------- Loại phí -----------------------------

    @Transactional(readOnly = true)
    public List<FeeTypeSummary> findFeeTypes(FeeTypeFilter filter) {
        return feeTypeRepository.search(filter.calculationMethod(), SearchUtil.likePattern(filter.keyword()))
                .stream().map(mapper::toSummary).toList();
    }

    @Transactional(readOnly = true)
    public FeeTypeDetail getFeeType(Long id) {
        return toDetail(feeType(id));
    }

    @Transactional
    public FeeTypeDetail createFeeType(FeeTypeCreateRequest request) {
        if (request.vehicleType() != null && request.calculationMethod() != CalculationMethod.FIXED) {
            throw new BadRequestException("Phí gửi xe phải dùng cách tính Cố định");
        }
        FeeType feeType = new FeeType();
        feeType.setName(availableName(request.name(), null));
        feeType.setDescription(SearchUtil.trimToNull(request.description()));
        feeType.setCalculationMethod(request.calculationMethod());
        feeType.setVehicleType(request.vehicleType());
        feeType.setUnitPrice(orZero(request.unitPrice()));
        feeType.setMandatory(request.calculationMethod() != CalculationMethod.VOLUNTARY);
        return toDetail(feeTypeRepository.save(feeType));
    }

    @Transactional
    public FeeTypeDetail updateFeeType(Long id, FeeTypeUpdateRequest request) {
        FeeType feeType = feeType(id);
        feeType.setName(availableName(request.name(), feeType.getName()));
        feeType.setDescription(SearchUtil.trimToNull(request.description()));
        feeType.setUnitPrice(orZero(request.unitPrice()));
        return toDetail(feeType);
    }

    @Transactional
    public void deleteFeeType(Long id) {
        FeeType feeType = feeType(id);
        if (feePeriodRepository.countByFeeTypeId(id) > 0) {
            throw new ConflictException("Không thể xóa loại phí đã có đợt thu: " + feeType.getName());
        }
        feeTypeRepository.delete(feeType);
    }

    // ----------------------------- Đợt thu ------------------------------

    @Transactional(readOnly = true)
    public List<FeePeriodSummary> findFeePeriods(FeePeriodFilter filter) {
        Map<Long, PeriodTotals> totals = totalsByPeriod();
        return feePeriodRepository.search(filter.feeTypeId()).stream()
                .filter(p -> filter.status() == null || statusOf(p) == filter.status())
                .map(p -> mapper.toSummary(p, statusOf(p), totals.get(p.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public FeePeriodDetail getFeePeriod(Long id) {
        return toDetail(feePeriod(id));
    }

    /** Tạo đợt thu và tự sinh hóa đơn cho các căn hộ. */
    @Transactional
    public FeePeriodDetail createFeePeriod(FeePeriodCreateRequest request) {
        checkDates(request.startDate(), request.endDate());
        FeeType feeType = feeType(request.feeTypeId());
        BigDecimal unitPrice = request.unitPrice() == null ? feeType.getUnitPrice() : request.unitPrice();
        if (feeType.getCalculationMethod() == CalculationMethod.VOLUNTARY) {
            unitPrice = BigDecimal.ZERO;
        } else if (unitPrice.signum() == 0) {
            throw new BadRequestException("Đơn giá phải lớn hơn 0");
        }

        FeePeriod period = new FeePeriod();
        period.setFeeType(feeType);
        period.setName(availablePeriodName(feeType.getId(), request.name(), null));
        period.setUnitPrice(unitPrice);
        period.setStartDate(request.startDate());
        period.setEndDate(request.endDate());
        period.setDescription(SearchUtil.trimToNull(request.description()));
        feePeriodRepository.save(period);

        if (billService.generateBills(period) == 0) {
            throw new BadRequestException("Không có căn hộ nào phải nộp khoản này (VD: chưa có xe nào đang gửi)");
        }
        return toDetail(period);
    }

    @Transactional
    public FeePeriodDetail updateFeePeriod(Long id, FeePeriodUpdateRequest request) {
        checkDates(request.startDate(), request.endDate());
        FeePeriod period = feePeriod(id);
        period.setName(availablePeriodName(period.getFeeType().getId(), request.name(), period.getName()));
        period.setStartDate(request.startDate());
        period.setEndDate(request.endDate());
        period.setDescription(SearchUtil.trimToNull(request.description()));
        return toDetail(period);
    }

    /** Tạo thêm hóa đơn cho căn hộ / xe mới phát sinh sau khi đã tạo đợt thu. */
    @Transactional
    public FeePeriodDetail generateMissingBills(Long id) {
        FeePeriod period = feePeriod(id);
        billService.generateBills(period);
        return toDetail(period);
    }

    @Transactional
    public void deleteFeePeriod(Long id) {
        FeePeriod period = feePeriod(id);
        if (paymentRepository.existsByBillFeePeriodId(id)) {
            throw new ConflictException("Không thể xóa đợt thu đã có hộ nộp tiền: " + period.getName());
        }
        billRepository.deleteByPeriod(id);
        feePeriodRepository.delete(period);
    }

    // ------------------------------------------------------------------

    private FeeType feeType(Long id) {
        return feeTypeRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy loại phí id=" + id));
    }

    private FeePeriod feePeriod(Long id) {
        return feePeriodRepository.findWithFeeType(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy đợt thu id=" + id));
    }

    private FeeTypeDetail toDetail(FeeType feeType) {
        return mapper.toDetail(feeType, feePeriodRepository.countByFeeTypeId(feeType.getId()));
    }

    private FeePeriodDetail toDetail(FeePeriod period) {
        return mapper.toDetail(period, statusOf(period), totalsByPeriod().get(period.getId()));
    }

    private Map<Long, PeriodTotals> totalsByPeriod() {
        return billRepository.sumByPeriod().stream()
                .collect(Collectors.toMap(PeriodTotals::getFeePeriodId, Function.identity()));
    }

    private static FeePeriodStatus statusOf(FeePeriod period) {
        return FeePeriodStatus.of(period.getStartDate(), period.getEndDate(), LocalDate.now());
    }

    private String availableName(String rawName, String currentName) {
        String name = rawName.trim();
        if (!name.equals(currentName) && feeTypeRepository.existsByName(name)) {
            throw new ConflictException("Loại phí đã tồn tại: " + name);
        }
        return name;
    }

    private String availablePeriodName(Long feeTypeId, String rawName, String currentName) {
        String name = rawName.trim();
        if (!name.equals(currentName) && feePeriodRepository.existsByFeeTypeIdAndName(feeTypeId, name)) {
            throw new ConflictException("Loại phí này đã có đợt thu tên: " + name);
        }
        return name;
    }

    private static void checkDates(LocalDate start, LocalDate end) {
        if (end.isBefore(start)) {
            throw new BadRequestException("Ngày kết thúc phải sau ngày bắt đầu");
        }
    }

    private static BigDecimal orZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
