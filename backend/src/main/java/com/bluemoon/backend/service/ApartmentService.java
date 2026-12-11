package com.bluemoon.backend.service;

import com.bluemoon.backend.dto.apartment.ApartmentCreateRequest;
import com.bluemoon.backend.dto.apartment.ApartmentDetail;
import com.bluemoon.backend.dto.apartment.ApartmentFilter;
import com.bluemoon.backend.dto.apartment.ApartmentSummary;
import com.bluemoon.backend.dto.apartment.ApartmentUpdateRequest;
import com.bluemoon.backend.entity.Apartment;
import com.bluemoon.backend.exception.ConflictException;
import com.bluemoon.backend.exception.NotFoundException;
import com.bluemoon.backend.mapper.ApartmentMapper;
import com.bluemoon.backend.repository.ApartmentRepository;
import com.bluemoon.backend.repository.BillRepository;
import com.bluemoon.backend.repository.ResidentRepository;
import com.bluemoon.backend.repository.UserRepository;
import com.bluemoon.backend.repository.VehicleRepository;
import com.bluemoon.backend.util.ExcelExportUtil;
import com.bluemoon.backend.util.SearchUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Locale;

/** Nghiệp vụ quản lý căn hộ. */
@Service
@RequiredArgsConstructor
public class ApartmentService {

    private final ApartmentRepository apartmentRepository;
    private final ResidentRepository residentRepository;
    private final BillRepository billRepository;
    private final UserRepository userRepository;
    private final VehicleRepository vehicleRepository;
    private final ApartmentMapper mapper;
    private final ActivityLogService activityLogService;

    @Transactional(readOnly = true)
    public List<ApartmentSummary> findAll(ApartmentFilter filter) {
        return apartmentRepository.search(filter.floor(), filter.status(), SearchUtil.likePattern(filter.keyword()))
                .stream().map(mapper::toSummary).toList();
    }

    /** Xuất danh sách căn hộ theo bộ lọc hiện tại ra file Excel. */
    @Transactional(readOnly = true)
    public byte[] exportExcel(ApartmentFilter filter) {
        List<Apartment> list = apartmentRepository.search(
                filter.floor(), filter.status(), SearchUtil.likePattern(filter.keyword()));
        return ExcelExportUtil.exportApartmentReport(list);
    }

    @Transactional(readOnly = true)
    public ApartmentDetail getDetail(Long id) {
        return mapper.toDetail(findEntity(id), residentRepository.findByApartmentIdOrderByIdAsc(id));
    }

    @Transactional(readOnly = true)
    public Apartment findEntity(Long id) {
        return apartmentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy căn hộ id=" + id));
    }

    @Transactional
    public ApartmentDetail create(ApartmentCreateRequest request) {
        Apartment apartment = mapper.toEntity(request);
        apartment.setApartmentCode(availableCode(request.apartmentCode(), null));
        apartment.setPhoneNumber(SearchUtil.trimToNull(request.phoneNumber()));
        Apartment saved = apartmentRepository.save(apartment);
        activityLogService.record("CREATE", "APARTMENT", "Thêm căn hộ " + saved.getApartmentCode());
        return mapper.toDetail(saved, List.of());
    }

    @Transactional
    public ApartmentDetail update(Long id, ApartmentUpdateRequest request) {
        Apartment apartment = findEntity(id);
        String code = availableCode(request.apartmentCode(), apartment.getApartmentCode());
        mapper.update(request, apartment);
        apartment.setApartmentCode(code);
        apartment.setPhoneNumber(SearchUtil.trimToNull(request.phoneNumber()));
        activityLogService.record("UPDATE", "APARTMENT", "Cập nhật căn hộ " + code);
        return getDetail(id);
    }

    @Transactional
    public void delete(Long id) {
        Apartment apartment = findEntity(id);
        if (billRepository.existsByApartmentId(id)) {
            throw new ConflictException("Không thể xóa căn hộ đã có hóa đơn (kể cả hóa đơn đã xóa): " + apartment.getApartmentCode());
        }
        if (userRepository.existsByApartmentId(id)) {
            throw new ConflictException("Không thể xóa căn hộ đang gắn với tài khoản cư dân: " + apartment.getApartmentCode());
        }
        if (vehicleRepository.existsByApartmentId(id)) {
            throw new ConflictException("Không thể xóa căn hộ đã đăng ký xe (kể cả xe đã xóa): " + apartment.getApartmentCode());
        }
        apartmentRepository.delete(apartment);
        activityLogService.record("DELETE", "APARTMENT", "Xóa căn hộ " + apartment.getApartmentCode());
    }

    /** Chuẩn hóa mã căn hộ và kiểm tra chưa bị căn khác dùng. */
    private String availableCode(String rawCode, String currentCode) {
        String code = rawCode.trim().toUpperCase(Locale.ROOT);
        if (!code.equals(currentCode) && apartmentRepository.existsByApartmentCode(code)) {
            throw new ConflictException("Mã căn hộ đã tồn tại: " + code);
        }
        return code;
    }
}
