package com.bluemoon.backend.service;

import com.bluemoon.backend.dto.resident.ResidentCreateRequest;
import com.bluemoon.backend.dto.resident.ResidentDetail;
import com.bluemoon.backend.dto.resident.ResidentFilter;
import com.bluemoon.backend.dto.resident.ResidentSummary;
import com.bluemoon.backend.dto.resident.ResidentUpdateRequest;
import com.bluemoon.backend.entity.Apartment;
import com.bluemoon.backend.entity.Resident;
import com.bluemoon.backend.enums.ApartmentStatus;
import com.bluemoon.backend.enums.ResidentStatus;
import com.bluemoon.backend.exception.ConflictException;
import com.bluemoon.backend.exception.NotFoundException;
import com.bluemoon.backend.mapper.ResidentMapper;
import com.bluemoon.backend.repository.ResidentRepository;
import com.bluemoon.backend.util.SearchUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

/**
 * Quản lý nhân khẩu (chủ hộ, thành viên, tạm trú, tạm vắng).
 * Mỗi lần thêm / sửa / xóa sẽ cập nhật lại căn hộ: số nhân khẩu, tên chủ hộ, tình trạng có người ở.
 */
@Service
@RequiredArgsConstructor
public class ResidentService {

    private final ResidentRepository residentRepository;
    private final ApartmentService apartmentService;
    private final ResidentMapper mapper;

    @Transactional(readOnly = true)
    public List<ResidentSummary> findAll(ResidentFilter filter) {
        return residentRepository.search(filter.apartmentId(), filter.status(), SearchUtil.likePattern(filter.keyword()))
                .stream().map(mapper::toSummary).toList();
    }

    @Transactional(readOnly = true)
    public ResidentDetail getDetail(Long id) {
        return mapper.toDetail(findEntity(id));
    }

    @Transactional
    public ResidentDetail create(ResidentCreateRequest request) {
        Resident resident = mapper.toEntity(request, apartmentService.findEntity(request.apartmentId()));
        residentRepository.save(resident);
        syncApartment(resident.getApartment());
        return mapper.toDetail(resident);
    }

    @Transactional
    public ResidentDetail update(Long id, ResidentUpdateRequest request) {
        Resident resident = findEntity(id);
        mapper.update(request, resident);
        syncApartment(resident.getApartment());
        return mapper.toDetail(resident);
    }

    @Transactional
    public void delete(Long id) {
        Resident resident = findEntity(id);
        Apartment apartment = resident.getApartment();
        residentRepository.delete(resident);
        syncApartment(apartment);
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
