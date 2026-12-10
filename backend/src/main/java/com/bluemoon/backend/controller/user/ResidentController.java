package com.bluemoon.backend.controller.user;

import com.bluemoon.backend.dto.apartment.ApartmentDetail;
import com.bluemoon.backend.dto.bill.BillSummary;
import com.bluemoon.backend.dto.vehicle.VehicleSummary;
import com.bluemoon.backend.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

/** [USER] API cho cư dân: chỉ xem được dữ liệu của căn hộ mình (xác định theo Token). */
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class ResidentController {

    private final UserService userService;

    @GetMapping("/my-apartment")
    public ApartmentDetail myApartment(Authentication authentication) {
        return userService.getMyApartment(authentication.getName());
    }

    @GetMapping("/my-bills")
    public List<BillSummary> myBills(Authentication authentication) {
        return userService.getMyBills(authentication.getName());
    }

    @GetMapping("/my-vehicles")
    public List<VehicleSummary> myVehicles(Authentication authentication) {
        return userService.getMyVehicles(authentication.getName());
    }
}
