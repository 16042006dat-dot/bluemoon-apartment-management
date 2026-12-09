package com.bluemoon.backend.service;

import com.bluemoon.backend.dto.ResidentRequest;
import com.bluemoon.backend.entity.Apartment;
import com.bluemoon.backend.entity.Resident;
import com.bluemoon.backend.enums.ApartmentStatus;
import com.bluemoon.backend.enums.ResidentStatus;
import com.bluemoon.backend.exception.ConflictException;
import com.bluemoon.backend.exception.NotFoundException;
import com.bluemoon.backend.repository.ApartmentRepository;
import com.bluemoon.backend.repository.ResidentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Quản lý nhân khẩu (chủ hộ, thành viên, tạm trú, tạm vắng).
 * Mỗi lần thay đổi sẽ cập nhật lại căn hộ: số nhân khẩu, tên chủ hộ, tình trạng có người ở.
 */
@Service
@RequiredArgsConstructor
public class ResidentService {

    private final ResidentRepository residentRepository;
    private final ApartmentRepository apartmentRepository;
    private final ApartmentService apartmentService;

    @Transactional(readOnly = true)
    public List<Resident> findAll(Long apartmentId, ResidentStatus status) {
        List<Resident> list = apartmentId != null
                ? residentRepository.findByApartmentIdOrderByIdAsc(apartmentId)
                : status != null
                ? residentRepository.findByStatusOrderByApartmentApartmentCodeAsc(status)
                : residentRepository.findAllByOrderByApartmentApartmentCodeAscIdAsc();
        if (apartmentId != null && status != null) {
            list = list.stream().filter(r -> r.getStatus() == status).toList();
        }
        return list;
    }

    @Transactional(readOnly = true)
    public Resident findById(Long id) {
        return residentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy nhân khẩu id=" + id));
    }

    @Transactional
    public Resident create(ResidentRequest request) {
        Resident resident = new Resident();
        copy(request, resident);
        ensureSingleHead(resident);
        Resident saved = residentRepository.save(resident);
        syncApartment(saved.getApartment());
        return saved;
    }

    @Transactional
    public Resident update(Long id, ResidentRequest request) {
        Resident resident = findById(id);
        Apartment oldApartment = resident.getApartment();
        copy(request, resident);
        ensureSingleHead(resident);
        Resident saved = residentRepository.save(resident);
        syncApartment(saved.getApartment());
        if (!oldApartment.getId().equals(saved.getApartment().getId())) {
            syncApartment(oldApartment);
        }
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        Resident resident = findById(id);
        Apartment apartment = resident.getApartment();
        residentRepository.delete(resident);
        residentRepository.flush();
        syncApartment(apartment);
    }

    /**
     * Cập nhật căn hộ theo danh sách nhân khẩu:
     * số nhân khẩu = thường trú + tạm trú (không tính tạm vắng), tên chủ hộ, tình trạng có người ở.
     */
    @Transactional
    public void syncApartment(Apartment apartment) {
        List<Resident> residents = residentRepository.findByApartmentIdOrderByIdAsc(apartment.getId());
        int living = (int) residents.stream().filter(r -> r.getStatus() != ResidentStatus.TEMP_AWAY).count();
        apartment.setNumberOfMembers(living);
        apartment.setStatus(residents.isEmpty() ? ApartmentStatus.EMPTY : ApartmentStatus.OCCUPIED);
        apartment.setOwnerName(residents.stream()
                .filter(Resident::isHeadOfHousehold)
                .map(Resident::getFullName)
                .findFirst()
                .orElse(null));
        apartmentRepository.save(apartment);
    }

    // ------------------------------------------------------------------

    /** Mỗi căn hộ chỉ có 1 chủ hộ. */
    private void ensureSingleHead(Resident resident) {
        if (!resident.isHeadOfHousehold()) {
            return;
        }
        boolean otherHead = residentRepository.findByApartmentIdOrderByIdAsc(resident.getApartment().getId()).stream()
                .anyMatch(r -> r.isHeadOfHousehold() && !r.getId().equals(resident.getId()));
        if (otherHead) {
            throw new ConflictException("Căn hộ " + resident.getApartment().getApartmentCode() + " đã có chủ hộ");
        }
    }

    private void copy(ResidentRequest request, Resident resident) {
        resident.setApartment(apartmentService.findById(request.apartmentId()));
        resident.setFullName(request.fullName().trim());
        resident.setDob(request.dob());
        resident.setIdCard(request.idCard() == null || request.idCard().isBlank() ? null : request.idCard().trim());
        String relation = request.relation().trim();
        resident.setRelation(relation.equalsIgnoreCase(Resident.HEAD_OF_HOUSEHOLD) ? Resident.HEAD_OF_HOUSEHOLD : relation);
        resident.setStatus(request.status() == null ? ResidentStatus.RESIDENT : request.status());
    }
}
