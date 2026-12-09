package com.bluemoon.backend.service;

import com.bluemoon.backend.dto.VehicleRequest;
import com.bluemoon.backend.entity.Vehicle;
import com.bluemoon.backend.enums.VehicleType;
import com.bluemoon.backend.exception.BadRequestException;
import com.bluemoon.backend.exception.ConflictException;
import com.bluemoon.backend.exception.NotFoundException;
import com.bluemoon.backend.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

/**
 * Quản lý xe gửi và tính phí gửi xe (70.000đ/xe máy, 1.200.000đ/ô tô mỗi tháng).
 */
@Service
@RequiredArgsConstructor
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final ApartmentService apartmentService;

    /** Tóm tắt phí gửi xe của 1 căn hộ. */
    public record VehicleFeeSummary(Long apartmentId, long motorbikes, long cars, BigDecimal monthlyFee) {}

    @Transactional(readOnly = true)
    public List<Vehicle> findAll(Long apartmentId) {
        if (apartmentId != null) {
            return vehicleRepository.findByApartmentIdOrderByLicensePlateAsc(apartmentId);
        }
        return vehicleRepository.findAllByOrderByApartmentApartmentCodeAscLicensePlateAsc();
    }

    @Transactional(readOnly = true)
    public Vehicle findById(Long id) {
        return vehicleRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy xe id=" + id));
    }

    @Transactional
    public Vehicle create(VehicleRequest request) {
        String plate = validate(request);
        if (vehicleRepository.existsByLicensePlate(plate)) {
            throw new ConflictException("Biển số đã được đăng ký: " + plate);
        }
        Vehicle vehicle = new Vehicle();
        copy(request, plate, vehicle);
        return vehicleRepository.save(vehicle);
    }

    @Transactional
    public Vehicle update(Long id, VehicleRequest request) {
        String plate = validate(request);
        Vehicle vehicle = findById(id);
        if (!plate.equals(vehicle.getLicensePlate()) && vehicleRepository.existsByLicensePlate(plate)) {
            throw new ConflictException("Biển số đã được đăng ký: " + plate);
        }
        copy(request, plate, vehicle);
        return vehicleRepository.save(vehicle);
    }

    @Transactional
    public void delete(Long id) {
        vehicleRepository.delete(findById(id));
    }

    /** Tổng phí gửi xe / tháng của căn hộ (chỉ tính xe đang gửi). */
    @Transactional(readOnly = true)
    public VehicleFeeSummary getFeeSummary(Long apartmentId) {
        List<Vehicle> vehicles = vehicleRepository.findByApartmentIdAndActiveTrue(apartmentId);
        long motorbikes = vehicles.stream().filter(v -> v.getVehicleType() == VehicleType.MOTORBIKE).count();
        long cars = vehicles.stream().filter(v -> v.getVehicleType() == VehicleType.CAR).count();
        return new VehicleFeeSummary(apartmentId, motorbikes, cars, monthlyFeeOf(vehicles));
    }

    @Transactional(readOnly = true)
    public BigDecimal calculateMonthlyFee(Long apartmentId) {
        return monthlyFeeOf(vehicleRepository.findByApartmentIdAndActiveTrue(apartmentId));
    }

    // ------------------------------------------------------------------

    private static BigDecimal monthlyFeeOf(List<Vehicle> vehicles) {
        return vehicles.stream().map(Vehicle::getMonthlyFee).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Kiểm tra dữ liệu, trả về biển số đã chuẩn hóa (viết hoa, bỏ khoảng trắng). */
    private static String validate(VehicleRequest request) {
        if (request == null || request.apartmentId() == null) {
            throw new BadRequestException("Phải chọn căn hộ cho xe");
        }
        if (request.vehicleType() == null) {
            throw new BadRequestException("Phải chọn loại xe (MOTORBIKE / CAR)");
        }
        if (request.licensePlate() == null || request.licensePlate().isBlank()) {
            throw new BadRequestException("Biển số xe không được để trống");
        }
        String plate = request.licensePlate().replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
        if (plate.length() > 20) {
            throw new BadRequestException("Biển số xe tối đa 20 ký tự");
        }
        return plate;
    }

    private void copy(VehicleRequest request, String plate, Vehicle vehicle) {
        vehicle.setApartment(apartmentService.findById(request.apartmentId()));
        vehicle.setLicensePlate(plate);
        vehicle.setVehicleType(request.vehicleType());
        vehicle.setBrand(request.brand() == null || request.brand().isBlank() ? null : request.brand().trim());
        vehicle.setActive(request.active() == null || request.active());
    }
}
