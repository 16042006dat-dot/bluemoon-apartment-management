package com.bluemoon.backend.service;

import com.bluemoon.backend.entity.Apartment;
import com.bluemoon.backend.enums.ApartmentStatus;
import com.bluemoon.backend.exception.BadRequestException;
import com.bluemoon.backend.exception.ConflictException;
import com.bluemoon.backend.exception.NotFoundException;
import com.bluemoon.backend.repository.ApartmentRepository;
import com.bluemoon.backend.repository.PaymentRepository;
import com.bluemoon.backend.repository.UserRepository;
import com.bluemoon.backend.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Nghiệp vụ quản lý căn hộ.
 */
@Service
@RequiredArgsConstructor
public class ApartmentService {


    private final ApartmentRepository apartmentRepository;
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final VehicleRepository vehicleRepository;

    @Transactional(readOnly = true)
    public List<Apartment> findAll(Integer floor) {
        if (floor != null) {
            return apartmentRepository.findByFloorOrderByApartmentCodeAsc(floor);
        }
        return apartmentRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Apartment findById(Long id) {
        return apartmentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy căn hộ id=" + id));
    }

    @Transactional
    public Apartment create(Apartment request) {
        validate(request);
        String code = request.getApartmentCode().trim().toUpperCase(java.util.Locale.ROOT);
        if (apartmentRepository.existsByApartmentCode(code)) {
            throw new ConflictException("Mã căn hộ đã tồn tại: " + code);
        }

        Apartment apartment = new Apartment();
        apartment.setApartmentCode(code);
        copyFields(request, apartment);
        return apartmentRepository.save(apartment);
    }

    @Transactional
    public Apartment update(Long id, Apartment request) {
        validate(request);
        Apartment apartment = findById(id);

        String code = request.getApartmentCode().trim().toUpperCase(java.util.Locale.ROOT);
        if (!code.equals(apartment.getApartmentCode()) && apartmentRepository.existsByApartmentCode(code)) {
            throw new ConflictException("Mã căn hộ đã tồn tại: " + code);
        }

        apartment.setApartmentCode(code);
        copyFields(request, apartment);
        return apartmentRepository.save(apartment);
    }

    @Transactional
    public void delete(Long id) {
        Apartment apartment = findById(id);
        if (paymentRepository.existsByApartmentId(apartment.getId())) {
            throw new ConflictException("Không thể xóa căn hộ đã có phiếu thu: " + apartment.getApartmentCode());
        }
        if (userRepository.existsByApartmentId(apartment.getId())) {
            throw new ConflictException("Không thể xóa căn hộ đang gắn với tài khoản cư dân: " + apartment.getApartmentCode());
        }
        if (vehicleRepository.existsByApartmentId(apartment.getId())) {
            throw new ConflictException("Không thể xóa căn hộ đang có xe gửi: " + apartment.getApartmentCode());
        }
        apartmentRepository.delete(apartment);
    }

    // ------------------------------------------------------------------

    private void copyFields(Apartment source, Apartment target) {
        target.setFloor(source.getFloor());
        target.setArea(source.getArea());
        target.setOwnerName(source.getOwnerName());
        target.setPhoneNumber(source.getPhoneNumber());
        target.setNumberOfMembers(source.getNumberOfMembers() == null ? 0 : source.getNumberOfMembers());
        target.setStatus(source.getStatus() == null ? ApartmentStatus.EMPTY : source.getStatus());
    }

    private void validate(Apartment request) {
        if (request.getApartmentCode() == null || request.getApartmentCode().isBlank()) {
            throw new BadRequestException("Mã căn hộ không được để trống");
        }
        if (request.getFloor() == null || request.getFloor() < 1) {
            throw new BadRequestException("Tầng phải là số nguyên >= 1");
        }
        if (request.getArea() == null || request.getArea().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Diện tích phải lớn hơn 0");
        }
        if (request.getNumberOfMembers() != null && request.getNumberOfMembers() < 0) {
            throw new BadRequestException("Số nhân khẩu không được âm");
        }
    }
}
