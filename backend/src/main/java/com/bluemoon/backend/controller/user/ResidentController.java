package com.bluemoon.backend.controller.user;

import com.bluemoon.backend.entity.Apartment;
import com.bluemoon.backend.entity.Payment;
import com.bluemoon.backend.entity.Vehicle;
import com.bluemoon.backend.service.UserService;
import com.bluemoon.backend.service.VehicleService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * [USER] API cho cư dân: chỉ xem được căn hộ và phiếu thu của chính mình.
 */
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class ResidentController {

    private final UserService userService;
    private final VehicleService vehicleService;

    /** GET /api/user/my-apartment */
    @GetMapping("/my-apartment")
    public Apartment myApartment(Authentication authentication) {
        return userService.getMyApartment(authentication.getName());
    }

    /** GET /api/user/my-payments */
    @GetMapping("/my-payments")
    public List<Payment> myPayments(Authentication authentication) {
        return userService.getMyPayments(authentication.getName());
    }

    /** GET /api/user/my-vehicles -> các xe gửi của căn hộ mình */
    @GetMapping("/my-vehicles")
    public List<Vehicle> myVehicles(Authentication authentication) {
        return vehicleService.findAll(userService.getMyApartment(authentication.getName()).getId());
    }
}
