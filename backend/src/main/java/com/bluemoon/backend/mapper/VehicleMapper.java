package com.bluemoon.backend.mapper;

import com.bluemoon.backend.dto.vehicle.VehicleDetail;
import com.bluemoon.backend.dto.vehicle.VehicleSummary;
import com.bluemoon.backend.entity.Vehicle;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import java.math.BigDecimal;

@Mapper(config = MapperSettings.class)
public interface VehicleMapper {

    @Mapping(target = "apartmentId", source = "vehicle.apartment.id")
    @Mapping(target = "apartmentCode", source = "vehicle.apartment.apartmentCode")
    @Mapping(target = "monthlyFee", source = "monthlyFee")
    VehicleSummary toSummary(Vehicle vehicle, BigDecimal monthlyFee);

    @Mapping(target = "apartmentId", source = "vehicle.apartment.id")
    @Mapping(target = "apartmentCode", source = "vehicle.apartment.apartmentCode")
    @Mapping(target = "ownerName", source = "vehicle.apartment.ownerName")
    @Mapping(target = "monthlyFee", source = "monthlyFee")
    VehicleDetail toDetail(Vehicle vehicle, BigDecimal monthlyFee);
}
