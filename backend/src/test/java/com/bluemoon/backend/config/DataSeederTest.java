package com.bluemoon.backend.config;

import com.bluemoon.backend.entity.Apartment;
import com.bluemoon.backend.entity.Resident;
import com.bluemoon.backend.enums.ApartmentStatus;
import com.bluemoon.backend.repository.ApartmentRepository;
import com.bluemoon.backend.repository.ResidentRepository;
import com.bluemoon.backend.validation.PhoneNumberValidator;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.Mockito.*;

class DataSeederTest {

    @Test
    @SuppressWarnings("unchecked")
    void seeds50ApartmentsOn10FloorsWithHouseholds() {
        ApartmentRepository apartmentRepo = mock(ApartmentRepository.class);
        ResidentRepository residentRepo = mock(ResidentRepository.class);
        AtomicLong ids = new AtomicLong();
        List<Resident> savedResidents = new ArrayList<>();

        when(apartmentRepo.findAll()).thenReturn(List.of());
        when(apartmentRepo.save(any(Apartment.class))).thenAnswer(inv -> {
            Apartment a = inv.getArgument(0);
            if (a.getId() == null) a.setId(ids.incrementAndGet());
            return a;
        });
        when(residentRepo.existsByApartmentId(any())).thenReturn(false);
        when(residentRepo.saveAll(anyIterable())).thenAnswer(inv -> {
            ((Iterable<Resident>) inv.getArgument(0)).forEach(savedResidents::add);
            return null;
        });

        new DataSeeder(apartmentRepo, residentRepo).run();

        // 50 căn hộ, mỗi tầng 5 căn
        assertEquals(50, ids.get());
        Map<Long, List<Resident>> byApartment = savedResidents.stream()
                .collect(Collectors.groupingBy(r -> r.getApartment().getId()));
        assertEquals(42, byApartment.size(), "50 căn - 8 căn để trống = 42 hộ");

        PhoneNumberValidator phone = new PhoneNumberValidator();
        for (List<Resident> family : byApartment.values()) {
            assertEquals(1, family.stream().filter(Resident::isHeadOfHousehold).count(), "mỗi hộ đúng 1 chủ hộ");
            Apartment apt = family.get(0).getApartment();
            assertEquals(ApartmentStatus.OCCUPIED, apt.getStatus());
            assertEquals(family.stream().filter(Resident::isHeadOfHousehold).findFirst().orElseThrow().getFullName(),
                    apt.getOwnerName());
            assertTrue(phone.isValid(apt.getPhoneNumber(), null), apt.getPhoneNumber());
            family.forEach(r -> assertTrue(r.getIdCard() == null || r.getIdCard().matches("^[0-9]{12}$")));
        }
        assertTrue(DataSeeder.isVacantByDesign(2, 3));
        assertFalse(DataSeeder.isVacantByDesign(1, 1));
        assertEquals("A1005", DataSeeder.apartmentCode(10, 5));
    }
}
