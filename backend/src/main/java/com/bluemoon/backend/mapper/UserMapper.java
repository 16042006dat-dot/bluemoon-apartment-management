package com.bluemoon.backend.mapper;

import com.bluemoon.backend.dto.user.UserDetail;
import com.bluemoon.backend.dto.user.UserSummary;
import com.bluemoon.backend.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/** Không có trường mật khẩu nào trong các DTO này. */
@Mapper(config = MapperSettings.class)
public interface UserMapper {

    @Mapping(target = "apartmentId", source = "apartment.id")
    @Mapping(target = "apartmentCode", source = "apartment.apartmentCode")
    UserSummary toSummary(User user);

    @Mapping(target = "apartmentId", source = "apartment.id")
    @Mapping(target = "apartmentCode", source = "apartment.apartmentCode")
    UserDetail toDetail(User user);
}
