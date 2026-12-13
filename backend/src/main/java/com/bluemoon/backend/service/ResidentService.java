package com.bluemoon.backend.service;

import com.bluemoon.backend.dto.resident.ResidentCreateRequest;
import com.bluemoon.backend.dto.resident.ResidentDetail;
import com.bluemoon.backend.dto.resident.ResidentFilter;
import com.bluemoon.backend.dto.resident.ResidentSummary;
import com.bluemoon.backend.dto.resident.ResidentUpdateRequest;
import com.bluemoon.backend.entity.Apartment;
import com.bluemoon.backend.entity.Resident;
import com.bluemoon.backend.entity.User;
import com.bluemoon.backend.enums.ApartmentStatus;
import com.bluemoon.backend.enums.ResidentStatus;
import com.bluemoon.backend.exception.BadRequestException;
import com.bluemoon.backend.exception.ConflictException;
import com.bluemoon.backend.exception.NotFoundException;
import com.bluemoon.backend.mapper.ResidentMapper;
import com.bluemoon.backend.repository.ResidentRepository;
import com.bluemoon.backend.repository.UserRepository;
import com.bluemoon.backend.util.ExcelExportUtil;
import com.bluemoon.backend.util.SearchUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Quản lý nhân khẩu (chủ hộ, thành viên, tạm trú, tạm vắng).
 * Mỗi lần thêm / sửa / xóa sẽ cập nhật lại căn hộ: số nhân khẩu, tên chủ hộ, tình trạng có người ở.
 */
@Service
@RequiredArgsConstructor
public class ResidentService {

    private final ResidentRepository residentRepository;
    private final UserRepository userRepository;
    private final ApartmentService apartmentService;
    private final ResidentMapper mapper;
    private final ActivityLogService activityLogService;

    @Transactional(readOnly = true)
    public List<ResidentSummary> findAll(ResidentFilter filter) {
        List<Resident> residents = residentRepository.search(
                filter.apartmentId(), filter.status(), SearchUtil.likePattern(filter.keyword()));
        Map<Long, List<User>> usersWithAvatarByApt = userRepository.findWithApartmentAndAvatar().stream()
                .collect(Collectors.groupingBy(u -> u.getApartment().getId()));
        return residents.stream()
                .map(r -> withAvatar(mapper.toSummary(r), resolveAvatar(r, usersWithAvatarByApt)))
                .toList();
    }

    private static String resolveAvatar(Resident r, Map<Long, List<User>> usersByApt) {
        if (r.getApartment() == null) {
            return null;
        }
        List<User> aptUsers = usersByApt.get(r.getApartment().getId());
        if (aptUsers == null || aptUsers.isEmpty()) {
            return null;
        }
        return aptUsers.stream()
                .filter(u -> u.getFullName() != null && u.getFullName().equalsIgnoreCase(r.getFullName()))
                .map(User::getAvatarUrl)
                .findFirst()
                .orElseGet(() -> r.isHeadOfHousehold() ? aptUsers.get(0).getAvatarUrl() : null);
    }

    private static ResidentSummary withAvatar(ResidentSummary s, String avatarUrl) {
        return new ResidentSummary(
                s.id(), s.apartmentId(), s.apartmentCode(), s.fullName(), s.gender(),
                s.dob(), s.idCard(), s.relation(), s.status(),
                s.tempStartDate(), s.tempEndDate(), s.tempNote(), avatarUrl
        );
    }

    @Transactional(readOnly = true)
    public ResidentDetail getDetail(Long id) {
        return mapper.toDetail(findEntity(id));
    }

    @Transactional
    public ResidentDetail create(ResidentCreateRequest request) {
        Resident resident = mapper.toEntity(request, apartmentService.findEntity(request.apartmentId()));
        normalizeTemporaryStay(resident);
        ensureUniqueIdCard(resident.getIdCard(), null);
        residentRepository.save(resident);
        syncApartment(resident.getApartment());
        activityLogService.record("CREATE", "RESIDENT",
                "Thêm nhân khẩu " + resident.getFullName() + " vào căn hộ " + resident.getApartment().getApartmentCode());
        return mapper.toDetail(resident);
    }

    @Transactional
    public ResidentDetail update(Long id, ResidentUpdateRequest request) {
        Resident resident = findEntity(id);
        mapper.update(request, resident);
        normalizeTemporaryStay(resident);
        ensureUniqueIdCard(resident.getIdCard(), id);
        syncApartment(resident.getApartment());
        activityLogService.record("UPDATE", "RESIDENT",
                "Cập nhật nhân khẩu " + resident.getFullName() + " (" + resident.getStatus().getLabel()
                        + ") - căn hộ " + resident.getApartment().getApartmentCode());
        return mapper.toDetail(resident);
    }

    @Transactional
    public void delete(Long id) {
        Resident resident = findEntity(id);
        Apartment apartment = resident.getApartment();
        residentRepository.delete(resident);
        syncApartment(apartment);
        activityLogService.record("DELETE", "RESIDENT",
                "Xóa nhân khẩu " + resident.getFullName() + " khỏi căn hộ " + apartment.getApartmentCode());
    }

    /** Xuất báo cáo danh sách nhân khẩu / tạm trú / tạm vắng ra Excel (US04). */
    @Transactional(readOnly = true)
    public StatisticsService.ExcelFile exportExcel(Long apartmentId, ResidentStatus status) {
        List<Resident> residents = residentRepository.search(apartmentId, status, null);
        String scope = status != null ? "Tình trạng: " + status.getLabel() : "Phạm vi: toàn bộ nhân khẩu";
        if (apartmentId != null) {
            scope += " - Căn hộ " + apartmentService.findEntity(apartmentId).getApartmentCode();
        }
        String fileName = status != null
                ? "bao-cao-nhan-khau-" + status.name().toLowerCase() + ".xlsx"
                : "bao-cao-nhan-khau.xlsx";
        return new StatisticsService.ExcelFile(fileName, ExcelExportUtil.exportResidentReport(scope, residents));
    }

    private void ensureUniqueIdCard(String idCard, Long currentId) {
        if (idCard == null || idCard.isBlank()) {
            return;
        }
        boolean duplicate = currentId == null
                ? residentRepository.existsByIdCard(idCard)
                : residentRepository.existsByIdCardAndIdNot(idCard, currentId);
        if (duplicate) {
            throw new ConflictException("Số CCCD/CMND đã tồn tại trong hệ thống: " + idCard);
        }
    }

    private static void normalizeTemporaryStay(Resident resident) {
        if (resident.getStatus() == ResidentStatus.RESIDENT) {
            resident.setTempStartDate(null);
            resident.setTempEndDate(null);
            resident.setTempNote(null);
        } else if (resident.getTempStartDate() != null && resident.getTempEndDate() != null
                && resident.getTempEndDate().isBefore(resident.getTempStartDate())) {
            throw new BadRequestException("Ngày kết thúc tạm trú/tạm vắng phải sau hoặc bằng ngày bắt đầu");
        }
    }

    /**
     * Cập nhật căn hộ theo danh sách nhân khẩu:
     * số nhân khẩu = thường trú + tạm trú (không tính tạm vắng), tên chủ hộ, tình trạng có người ở.
     */
    private void syncApartment(Apartment apartment) {
        List<Resident> residents = residentRepository.findByApartmentIdOrderByIdAsc(apartment.getId());
        List<Resident> heads = residents.stream().filter(Resident::isHeadOfHousehold).toList();
        if (heads.size() > 1) {
            throw new ConflictException("Căn hộ " + apartment.getApartmentCode() + " đã có chủ hộ");
        }
        apartment.setNumberOfMembers(
                (int) residents.stream().filter(r -> r.getStatus() != ResidentStatus.TEMP_AWAY).count());
        apartment.setStatus(residents.isEmpty() ? ApartmentStatus.EMPTY : ApartmentStatus.OCCUPIED);
        apartment.setOwnerName(heads.isEmpty() ? null : heads.getFirst().getFullName());
    }

    private Resident findEntity(Long id) {
        return residentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy nhân khẩu id=" + id));
    }
}
