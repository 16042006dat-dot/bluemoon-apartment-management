package com.bluemoon.backend.service;

import com.bluemoon.backend.entity.FeePeriod;
import com.bluemoon.backend.entity.FeeType;
import com.bluemoon.backend.exception.BadRequestException;
import com.bluemoon.backend.exception.ConflictException;
import com.bluemoon.backend.exception.NotFoundException;
import com.bluemoon.backend.repository.FeePeriodRepository;
import com.bluemoon.backend.repository.FeeTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/**
 * Nghiệp vụ loại phí và đợt thu.
 */
@Service
@RequiredArgsConstructor
public class FeeService {

    private static final Set<String> VALID_METHODS = Set.of("PER_M2", "FIXED", "VOLUNTARY");

    private final FeeTypeRepository feeTypeRepository;
    private final FeePeriodRepository feePeriodRepository;

    // ----------------------------- Loại phí -----------------------------

    @Transactional(readOnly = true)
    public List<FeeType> findAllFeeTypes() {
        return feeTypeRepository.findAll();
    }

    @Transactional(readOnly = true)
    public FeeType findFeeType(Long id) {
        return feeTypeRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy loại phí id=" + id));
    }

    @Transactional
    public FeeType createFeeType(FeeType request) {
        if (request.getName() == null || request.getName().isBlank()) {
            throw new BadRequestException("Tên loại phí không được để trống");
        }
        String name = request.getName().trim();
        if (feeTypeRepository.existsByName(name)) {
            throw new ConflictException("Loại phí đã tồn tại: " + name);
        }
        String method = request.getCalculationMethod() == null ? "PER_M2" : request.getCalculationMethod();
        if (!VALID_METHODS.contains(method)) {
            throw new BadRequestException("Cách tính phải là PER_M2, FIXED hoặc VOLUNTARY");
        }
        BigDecimal unitPrice = request.getUnitPrice() == null ? BigDecimal.ZERO : request.getUnitPrice();
        if (unitPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Đơn giá không được âm");
        }

        FeeType feeType = new FeeType();
        feeType.setName(name);
        feeType.setDescription(request.getDescription());
        feeType.setUnitPrice(unitPrice);
        feeType.setCalculationMethod(method);
        feeType.setMandatory(!"VOLUNTARY".equals(method));
        return feeTypeRepository.save(feeType);
    }

    // ----------------------------- Đợt thu ------------------------------

    @Transactional(readOnly = true)
    public List<FeePeriod> findAllFeePeriods() {
        return feePeriodRepository.findAllByOrderByStartDateDesc();
    }

    @Transactional(readOnly = true)
    public FeePeriod findFeePeriod(Long id) {
        return feePeriodRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy đợt thu id=" + id));
    }

    @Transactional
    public FeePeriod createFeePeriod(FeePeriod request) {
        if (request.getName() == null || request.getName().isBlank()) {
            throw new BadRequestException("Tên đợt thu không được để trống");
        }
        if (request.getStartDate() == null || request.getEndDate() == null) {
            throw new BadRequestException("Cần có ngày bắt đầu và ngày kết thúc");
        }
        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new BadRequestException("Ngày kết thúc phải sau ngày bắt đầu");
        }
        String name = request.getName().trim();
        if (feePeriodRepository.existsByName(name)) {
            throw new ConflictException("Đợt thu đã tồn tại: " + name);
        }

        FeePeriod feePeriod = new FeePeriod();
        feePeriod.setName(name);
        feePeriod.setStartDate(request.getStartDate());
        feePeriod.setEndDate(request.getEndDate());
        feePeriod.setDescription(request.getDescription());
        return feePeriodRepository.save(feePeriod);
    }
}
