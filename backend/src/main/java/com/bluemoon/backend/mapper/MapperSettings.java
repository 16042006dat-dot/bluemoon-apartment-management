package com.bluemoon.backend.mapper;

import org.mapstruct.MapperConfig;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

/** Cấu hình chung: mapper là Spring bean, quên map trường nào thì báo lỗi ngay khi build. */
@MapperConfig(
        componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface MapperSettings {
}
