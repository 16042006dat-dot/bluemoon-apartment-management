package com.bluemoon.backend.mapper;

import com.bluemoon.backend.dto.fee.FeePeriodDetail;
import com.bluemoon.backend.dto.fee.FeePeriodSummary;
import com.bluemoon.backend.dto.fee.FeeTypeDetail;
import com.bluemoon.backend.dto.fee.FeeTypeSummary;
import com.bluemoon.backend.entity.FeePeriod;
import com.bluemoon.backend.entity.FeeType;
import com.bluemoon.backend.enums.FeePeriodStatus;
import com.bluemoon.backend.repository.BillRepository.PeriodTotals;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = MapperSettings.class)
public interface FeeMapper {

    FeeTypeSummary toSummary(FeeType feeType);

    @Mapping(target = "periodCount", source = "periodCount")
    FeeTypeDetail toDetail(FeeType feeType, long periodCount);

    /** totals = null khi đợt thu chưa có hóa đơn nào. */
    @Mapping(target = "feeTypeId", source = "period.feeType.id")
    @Mapping(target = "feeTypeName", source = "period.feeType.name")
    @Mapping(target = "calculationMethod", source = "period.feeType.calculationMethod")
    @Mapping(target = "vehicleType", source = "period.feeType.vehicleType")
    @Mapping(target = "status", source = "status")
    @Mapping(target = "totalDue", source = "totals.totalDue", defaultValue = "0")
    @Mapping(target = "totalCollected", source = "totals.totalCollected", defaultValue = "0")
    FeePeriodSummary toSummary(FeePeriod period, FeePeriodStatus status, PeriodTotals totals);

    @Mapping(target = "feeTypeId", source = "period.feeType.id")
    @Mapping(target = "feeTypeName", source = "period.feeType.name")
    @Mapping(target = "calculationMethod", source = "period.feeType.calculationMethod")
    @Mapping(target = "vehicleType", source = "period.feeType.vehicleType")
    @Mapping(target = "status", source = "status")
    @Mapping(target = "totalDue", source = "totals.totalDue", defaultValue = "0")
    @Mapping(target = "totalCollected", source = "totals.totalCollected", defaultValue = "0")
    FeePeriodDetail toDetail(FeePeriod period, FeePeriodStatus status, PeriodTotals totals);
}
