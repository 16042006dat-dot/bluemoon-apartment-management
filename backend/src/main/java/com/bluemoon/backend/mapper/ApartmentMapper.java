package com.bluemoon.backend.mapper;

import com.bluemoon.backend.dto.apartment.ApartmentCreateRequest;
import com.bluemoon.backend.dto.apartment.ApartmentDetail;
import com.bluemoon.backend.dto.apartment.ApartmentSummary;
import com.bluemoon.backend.dto.apartment.ApartmentUpdateRequest;
import com.bluemoon.backend.entity.Apartment;
import com.bluemoon.backend.entity.Resident;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import java.util.List;

@Mapper(config = MapperSettings.class, uses = ResidentMapper.class)
public interface ApartmentMapper {

    ApartmentSummary toSummary(Apartment apartment);

    @Mapping(target = "residents", source = "residents")
    ApartmentDetail toDetail(Apartment apartment, List<Resident> residents);

    /** ownerName, numberOfMembers, status do ResidentService tính từ danh sách nhân khẩu. */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "ownerName", ignore = true)
    @Mapping(target = "numberOfMembers", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Apartment toEntity(ApartmentCreateRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "ownerName", ignore = true)
    @Mapping(target = "numberOfMembers", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void update(ApartmentUpdateRequest request, @MappingTarget Apartment apartment);
}
