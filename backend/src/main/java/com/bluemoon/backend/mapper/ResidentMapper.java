package com.bluemoon.backend.mapper;

import com.bluemoon.backend.dto.resident.ResidentCreateRequest;
import com.bluemoon.backend.dto.resident.ResidentDetail;
import com.bluemoon.backend.dto.resident.ResidentSummary;
import com.bluemoon.backend.dto.resident.ResidentUpdateRequest;
import com.bluemoon.backend.entity.Apartment;
import com.bluemoon.backend.entity.Resident;
import com.bluemoon.backend.enums.ResidentStatus;
import com.bluemoon.backend.util.SearchUtil;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;

@Mapper(config = MapperSettings.class)
public interface ResidentMapper {

    @Mapping(target = "apartmentId", source = "apartment.id")
    @Mapping(target = "apartmentCode", source = "apartment.apartmentCode")
    @Mapping(target = "avatarUrl", ignore = true)
    ResidentSummary toSummary(Resident resident);

    @Mapping(target = "apartmentId", source = "apartment.id")
    @Mapping(target = "apartmentCode", source = "apartment.apartmentCode")
    ResidentDetail toDetail(Resident resident);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "apartment", source = "apartment")
    @Mapping(target = "fullName", source = "request.fullName", qualifiedByName = "trim")
    @Mapping(target = "gender", source = "request.gender", qualifiedByName = "trim")
    @Mapping(target = "idCard", source = "request.idCard", qualifiedByName = "trim")
    @Mapping(target = "relation", source = "request.relation", qualifiedByName = "relation")
    @Mapping(target = "status", source = "request.status", qualifiedByName = "status")
    @Mapping(target = "tempNote", source = "request.tempNote", qualifiedByName = "trim")
    Resident toEntity(ResidentCreateRequest request, Apartment apartment);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "apartment", ignore = true)
    @Mapping(target = "fullName", qualifiedByName = "trim")
    @Mapping(target = "gender", qualifiedByName = "trim")
    @Mapping(target = "idCard", qualifiedByName = "trim")
    @Mapping(target = "relation", qualifiedByName = "relation")
    @Mapping(target = "status", qualifiedByName = "status")
    @Mapping(target = "tempNote", qualifiedByName = "trim")
    void update(ResidentUpdateRequest request, @MappingTarget Resident resident);

    @Named("trim")
    default String trim(String value) {
        return SearchUtil.trimToNull(value);
    }

    /** "chủ hộ" -> "Chủ hộ" để luôn nhận ra chủ hộ. */
    @Named("relation")
    default String relation(String value) {
        String relation = value.trim();
        return Resident.HEAD_OF_HOUSEHOLD.equalsIgnoreCase(relation) ? Resident.HEAD_OF_HOUSEHOLD : relation;
    }

    @Named("status")
    default ResidentStatus status(ResidentStatus value) {
        return value == null ? ResidentStatus.RESIDENT : value;
    }
}
