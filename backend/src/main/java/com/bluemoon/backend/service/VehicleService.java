package com.bluemoon.backend.service;

import com.bluemoon.backend.dto.vehicle.VehicleCreateRequest;
import com.bluemoon.backend.dto.vehicle.VehicleDetail;
import com.bluemoon.backend.dto.vehicle.VehicleFilter;
import com.bluemoon.backend.dto.vehicle.VehicleSummary;
import com.bluemoon.backend.dto.vehicle.VehicleUpdateRequest;
import com.bluemoon.backend.entity.FeeType;
import com.bluemoon.backend.entity.Vehicle;
import com.bluemoon.backend.enums.VehicleType;
import com.bluemoon.backend.exception.ConflictException;
import com.bluemoon.backend.exception.NotFoundException;
import com.bluemoon.backend.mapper.VehicleMapper;
import com.bluemoon.backend.repository.FeeTypeRepository;
import com.bluemoon.backend.repository.VehicleRepository;
import com.bluemoon.backend.util.SearchUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Quản lý xe gửi. Hóa đơn của đợt thu đang mở tự cập nhật theo xe (xem VehicleBillingService). */
@Service
@RequiredArgsConstructor
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final FeeTypeRepository feeTypeRepository;
    private final ApartmentService apartmentService;
    private final VehicleBillingService vehicleBillingService;
    private final VehicleMapper mapper;

    @Transactional(readOnly = true)
    public List<VehicleSummary> findAll(VehicleFilter filter) {
        Map<VehicleType, BigDecimal> fees = new EnumMap<>(VehicleType.class);
        for (VehicleType type : VehicleType.values()) {
            fees.put(type, monthlyFee(type));
        }
        return vehicleRepository.search(filter.apartmentId(), filter.vehicleType(), filter.active()).stream()
                .map(v -> mapper.toSummary(v, fees.get(v.getVehicleType())))
                .toList();
    }

    @Transactional(readOnly = true)
    public VehicleDetail getDetail(Long id) {
        return toDetail(findEntity(id));
    }

    @Transactional
    public VehicleDetail create(VehicleCreateRequest request) {
        Vehicle vehicle = new Vehicle();
        apply(vehicle, request.apartmentId(), request.licensePlate(), request.vehicleType(),
                request.brand(), request.active());
        vehicleRepository.save(vehicle);
        vehicleBillingService.onCreated(vehicle);
        return toDetail(vehicle);
    }

    @Transactional
    public VehicleDetail update(Long id, VehicleUpdateRequest request) {
        Vehicle vehicle = findEntity(id);
        VehicleBillingService.Charge before = VehicleBillingService.Charge.of(vehicle);
        apply(vehicle, request.apartmentId(), request.licensePlate(), request.vehicleType(),
                request.brand(), request.active());
        vehicleBillingService.onUpdated(before, vehicle);
        return toDetail(vehicle);
    }

    @Transactional
    public void delete(Long id) {
        Vehicle vehicle = findEntity(id);
        VehicleBillingService.Charge before = VehicleBillingService.Charge.of(vehicle);
        vehicleRepository.delete(vehicle);
        vehicleBillingService.onDeleted(before, vehicle.getLicensePlate());
    }

    private void apply(Vehicle vehicle, Long apartmentId, String rawPlate, VehicleType type, String brand, Boolean active) {
        String plate = rawPlate.replace(" ", "").toUpperCase(Locale.ROOT);
        if (!plate.equals(vehicle.getLicensePlate()) && vehicleRepository.existsByLicensePlate(plate)) {
            throw new ConflictException("Biển số đã được đăng ký: " + plate);
        }
        vehicle.setApartment(apartmentService.findEntity(apartmentId));
        vehicle.setLicensePlate(plate);
        vehicle.setVehicleType(type);
        vehicle.setBrand(SearchUtil.trimToNull(brand));
        vehicle.setActive(active == null || active);
    }

    private VehicleDetail toDetail(Vehicle vehicle) {
        return mapper.toDetail(vehicle, monthlyFee(vehicle.getVehicleType()));
    }

    private BigDecimal monthlyFee(VehicleType type) {
        return feeTypeRepository.findFirstByVehicleTypeOrderByIdAsc(type).map(FeeType::getUnitPrice).orElse(BigDecimal.ZERO);
    }

    private Vehicle findEntity(Long id) {
        return vehicleRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy xe id=" + id));
    }
}
