package com.bluemoon.backend.controller;

import com.bluemoon.backend.entity.Apartment;
import com.bluemoon.backend.repository.ApartmentRepository;
import com.bluemoon.backend.repository.PaymentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/**
 * API quản lý căn hộ: xem, thêm, sửa, xóa.
 */
@RestController
@RequestMapping("/api/apartments")
public class ApartmentController {

    private static final Set<String> VALID_STATUSES = Set.of("EMPTY", "OCCUPIED");

    private final ApartmentRepository apartmentRepository;
    private final PaymentRepository paymentRepository;

    public ApartmentController(ApartmentRepository apartmentRepository, PaymentRepository paymentRepository) {
        this.apartmentRepository = apartmentRepository;
        this.paymentRepository = paymentRepository;
    }

    /** Lấy danh sách căn hộ, có thể lọc theo tầng: GET /api/apartments?floor=12 */
    @GetMapping
    public List<Apartment> getAll(@RequestParam(required = false) Integer floor) {
        if (floor != null) {
            return apartmentRepository.findByFloorOrderByApartmentCodeAsc(floor);
        }
        return apartmentRepository.findAll();
    }

    @GetMapping("/{id}")
    public Apartment getById(@PathVariable Long id) {
        return findOrThrow(id);
    }

    @PostMapping
    public ResponseEntity<Apartment> create(@RequestBody Apartment request) {
        validate(request);
        String code = request.getApartmentCode().trim();
        if (apartmentRepository.existsByApartmentCode(code)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Mã căn hộ đã tồn tại: " + code);
        }

        Apartment apartment = new Apartment();
        apartment.setApartmentCode(code);
        copyFields(request, apartment);
        return ResponseEntity.status(HttpStatus.CREATED).body(apartmentRepository.save(apartment));
    }

    @PutMapping("/{id}")
    public Apartment update(@PathVariable Long id, @RequestBody Apartment request) {
        validate(request);
        Apartment apartment = findOrThrow(id);

        String code = request.getApartmentCode().trim();
        if (!code.equals(apartment.getApartmentCode()) && apartmentRepository.existsByApartmentCode(code)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Mã căn hộ đã tồn tại: " + code);
        }

        apartment.setApartmentCode(code);
        copyFields(request, apartment);
        return apartmentRepository.save(apartment);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        Apartment apartment = findOrThrow(id);
        if (paymentRepository.existsByApartmentId(apartment.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Không thể xóa căn hộ đã có phiếu thu: " + apartment.getApartmentCode());
        }
        apartmentRepository.delete(apartment);
        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------

    private Apartment findOrThrow(Long id) {
        return apartmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy căn hộ id=" + id));
    }

    private void copyFields(Apartment source, Apartment target) {
        target.setFloor(source.getFloor());
        target.setArea(source.getArea());
        target.setOwnerName(source.getOwnerName());
        target.setPhoneNumber(source.getPhoneNumber());
        target.setNumberOfMembers(source.getNumberOfMembers() == null ? 0 : source.getNumberOfMembers());
        target.setStatus(source.getStatus() == null ? "EMPTY" : source.getStatus());
    }

    private void validate(Apartment request) {
        if (request.getApartmentCode() == null || request.getApartmentCode().isBlank()) {
            throw badRequest("Mã căn hộ không được để trống");
        }
        if (request.getFloor() == null || request.getFloor() < 1) {
            throw badRequest("Tầng phải là số nguyên >= 1");
        }
        if (request.getArea() == null || request.getArea().compareTo(BigDecimal.ZERO) <= 0) {
            throw badRequest("Diện tích phải lớn hơn 0");
        }
        if (request.getNumberOfMembers() != null && request.getNumberOfMembers() < 0) {
            throw badRequest("Số nhân khẩu không được âm");
        }
        if (request.getStatus() != null && !VALID_STATUSES.contains(request.getStatus())) {
            throw badRequest("Trạng thái phải là EMPTY hoặc OCCUPIED");
        }
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
