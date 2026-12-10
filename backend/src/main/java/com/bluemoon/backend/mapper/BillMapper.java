package com.bluemoon.backend.mapper;

import com.bluemoon.backend.dto.bill.BillDetail;
import com.bluemoon.backend.dto.bill.BillSummary;
import com.bluemoon.backend.dto.bill.PaymentSummary;
import com.bluemoon.backend.entity.Bill;
import com.bluemoon.backend.entity.Payment;
import com.bluemoon.backend.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import java.util.List;

@Mapper(config = MapperSettings.class)
public interface BillMapper {

    @Mapping(target = "apartmentId", source = "apartment.id")
    @Mapping(target = "apartmentCode", source = "apartment.apartmentCode")
    @Mapping(target = "ownerName", source = "apartment.ownerName")
    @Mapping(target = "feePeriodId", source = "feePeriod.id")
    @Mapping(target = "feePeriodName", source = "feePeriod.name")
    @Mapping(target = "feeTypeName", source = "feePeriod.feeType.name")
    @Mapping(target = "unitPrice", source = "feePeriod.unitPrice")
    BillSummary toSummary(Bill bill);

    @Mapping(target = "collectorName", source = "collector")
    PaymentSummary toSummary(Payment payment);

    @Mapping(target = "bill", source = "bill")
    @Mapping(target = "createdAt", source = "bill.createdAt")
    @Mapping(target = "payments", source = "payments")
    BillDetail toDetail(Bill bill, List<Payment> payments);

    default String collectorName(User collector) {
        return collector.getFullName() == null ? collector.getUsername() : collector.getFullName();
    }
}
