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
import com.bluemoon.backend.util.ExcelExportUtil;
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
    private final SoftDeleteService softDeleteService;
    private final VehicleMapper mapper;
    private final ActivityLogService activityLogService;

    @Transactional(readOnly = true)
    public List<VehicleSummary> findAll(VehicleFilter filter) {
        Map<VehicleType, BigDecimal> fees = new EnumMap<>(VehicleType.class);
        for (VehicleType type : VehicleType.values()) {
            fees.put(type, monthlyFee(type));
        }
        List<Vehicle> vehicles = filter.onlyDeleted()
                ? vehicleRepository.findDeleted(filter.apartmentId())
                : vehicleRepository.search(filter.apartmentId(), filter.vehicleType(), filter.active());
        return vehicles.stream()
                .map(v -> mapper.toSummary(v, fees.get(v.getVehicleType())))
                .toList();
    }

    @Transactional(readOnly = true)
    public VehicleDetail getDetail(Long id) {
        return toDetail(findEntity(id));
    }

    /** Xuất danh sách phương tiện theo bộ lọc hiện tại ra file Excel. */
    @Transactional(readOnly = true)
    public byte[] exportExcel(VehicleFilter filter) {
        List<Vehicle> list = vehicleRepository.search(filter.apartmentId(), filter.vehicleType(), filter.active());
        return ExcelExportUtil.exportVehicleReport(list);
    }

    @Transactional
    public VehicleDetail create(VehicleCreateRequest request) {
        Vehicle vehicle = new Vehicle();
        apply(vehicle, request.apartmentId(), request.licensePlate(), request.vehicleType(),
                request.brand(), request.active());
        vehicleRepository.save(vehicle);
        vehicleBillingService.onCreated(vehicle);
        activityLogService.record("CREATE", "VEHICLE",
                "Đăng ký xe " + vehicle.getLicensePlate() + " cho căn hộ " + vehicle.getApartment().getApartmentCode());
        return toDetail(vehicle);
    }

    @Transactional
    public VehicleDetail update(Long id, VehicleUpdateRequest request) {
        Vehicle vehicle = findEntity(id);
        VehicleBillingService.Charge before = VehicleBillingService.Charge.of(vehicle);
        apply(vehicle, request.apartmentId(), request.licensePlate(), request.vehicleType(),
                request.brand(), request.active());
        vehicleBillingService.onUpdated(before, vehicle);
        activityLogService.record("UPDATE", "VEHICLE",
                "Cập nhật xe " + vehicle.getLicensePlate() + " (căn hộ " + vehicle.getApartment().getApartmentCode() + ")");
        return toDetail(vehicle);
    }

    @Transactional
    public void delete(Long id) {
        Vehicle vehicle = findEntity(id);
        VehicleBillingService.Charge before = VehicleBillingService.Charge.of(vehicle);
        softDeleteService.delete(vehicle);
        vehicleBillingService.onDeleted(before, vehicle.getLicensePlate());
        activityLogService.record("DELETE", "VEHICLE",
                "Xóa mềm xe " + vehicle.getLicensePlate() + " (căn hộ " + vehicle.getApartment().getApartmentCode() + ")");
    }

    /** Khôi phục xe đã xóa; nếu xe đang gửi thì hóa đơn của đợt đang mở được tính lại như khi thêm xe. */
    @Transactional
    public VehicleDetail restore(Long id) {
        Vehicle vehicle = vehicleRepository.findById(id).filter(Vehicle::isDeleted)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy xe đã xóa id=" + id));
        if (vehicleRepository.existsByLicensePlateAndDeletedAtIsNull(vehicle.getLicensePlate())) {
            throw new ConflictException("Biển số đã được đăng ký lại cho xe khác: " + vehicle.getLicensePlate());
        }
        vehicle.markRestored();
        vehicleBillingService.onCreated(vehicle);
        activityLogService.record("UPDATE", "VEHICLE", "Khôi phục xe " + vehicle.getLicensePlate());
        return toDetail(vehicle);
    }

    private void apply(Vehicle vehicle, Long apartmentId, String rawPlate, VehicleType type, String brand, Boolean active) {
        String plate = rawPlate.replace(" ", "").toUpperCase(Locale.ROOT);
        if (!plate.equals(vehicle.getLicensePlate()) && vehicleRepository.existsByLicensePlateAndDeletedAtIsNull(plate)) {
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
        return vehicleRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy xe id=" + id));
    }
}
