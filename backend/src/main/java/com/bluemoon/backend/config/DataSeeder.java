package com.bluemoon.backend.config;

import com.bluemoon.backend.entity.Apartment;
import com.bluemoon.backend.enums.ApartmentStatus;
import com.bluemoon.backend.repository.ApartmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Tạo sẵn dữ liệu căn hộ mỗi khi app khởi động: 30 tầng x 5 căn = 150 căn hộ.
 * Mã căn hộ dạng A{tầng 2 chữ số}{số căn 2 chữ số}, VD: A0101, A1205, A3005.
 * Chỉ tạo những căn còn thiếu nên chạy lại nhiều lần không bị trùng.
 * Tắt bằng bluemoon.seed.enabled=false trong application.properties.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "bluemoon.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataSeeder implements CommandLineRunner {

    static final int TOTAL_FLOORS = 30;
    static final int APARTMENTS_PER_FLOOR = 5;

    /** Diện tích (m2) theo vị trí căn trên mỗi tầng: căn 01 ... căn 05. */
    private static final BigDecimal[] AREAS_BY_UNIT = {
            new BigDecimal("55.00"),
            new BigDecimal("68.50"),
            new BigDecimal("75.00"),
            new BigDecimal("92.00"),
            new BigDecimal("110.00")
    };

    private final ApartmentRepository apartmentRepository;

    @Override
    @Transactional
    public void run(String... args) {
        Set<String> existingCodes = apartmentRepository.findAll().stream()
                .map(Apartment::getApartmentCode)
                .collect(Collectors.toSet());

        List<Apartment> missing = new ArrayList<>();
        for (int floor = 1; floor <= TOTAL_FLOORS; floor++) {
            for (int unit = 1; unit <= APARTMENTS_PER_FLOOR; unit++) {
                String code = apartmentCode(floor, unit);
                if (!existingCodes.contains(code)) {
                    missing.add(newApartment(code, floor, AREAS_BY_UNIT[unit - 1]));
                }
            }
        }

        if (missing.isEmpty()) {
            log.info("DataSeeder: đã đủ {} căn hộ, không cần tạo thêm", TOTAL_FLOORS * APARTMENTS_PER_FLOOR);
            return;
        }
        apartmentRepository.saveAll(missing);
        log.info("DataSeeder: đã tạo {} căn hộ ({} tầng x {} căn)", missing.size(), TOTAL_FLOORS, APARTMENTS_PER_FLOOR);
    }

    static String apartmentCode(int floor, int unit) {
        return String.format("A%02d%02d", floor, unit);
    }

    private Apartment newApartment(String code, int floor, BigDecimal area) {
        Apartment apartment = new Apartment();
        apartment.setApartmentCode(code);
        apartment.setFloor(floor);
        apartment.setArea(area);
        apartment.setNumberOfMembers(0);
        apartment.setStatus(ApartmentStatus.EMPTY);
        return apartment;
    }
}
