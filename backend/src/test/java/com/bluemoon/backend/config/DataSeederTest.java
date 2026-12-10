package com.bluemoon.backend.config;

import com.bluemoon.backend.entity.Apartment;
import com.bluemoon.backend.entity.Resident;
import com.bluemoon.backend.entity.User;
import com.bluemoon.backend.enums.ApartmentStatus;
import com.bluemoon.backend.repository.ApartmentRepository;
import com.bluemoon.backend.repository.ResidentRepository;
import com.bluemoon.backend.repository.UserRepository;
import com.bluemoon.backend.validation.PhoneNumberValidator;
import com.bluemoon.backend.validation.StrongPasswordValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Files;
import java.nio.file.Path;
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
    void seeds50ApartmentsOn10FloorsWithHouseholds(@TempDir Path dir) throws Exception {
        ApartmentRepository apartmentRepo = mock(ApartmentRepository.class);
        ResidentRepository residentRepo = mock(ResidentRepository.class);
        UserRepository userRepo = mock(UserRepository.class);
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

        List<User> accounts = new ArrayList<>();
        when(userRepo.saveAll(anyIterable())).thenAnswer(inv -> {
            ((Iterable<User>) inv.getArgument(0)).forEach(accounts::add);
            return accounts;
        });
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
        DataSeeder seeder = new DataSeeder(apartmentRepo, residentRepo, userRepo, encoder);
        Path file = dir.resolve("tai-khoan-mau.csv");
        ReflectionTestUtils.setField(seeder, "accountsFile", file.toString());
        seeder.run();
        // Căn hộ,Chủ hộ,Tên đăng nhập,Mật khẩu ban đầu,Email
        Map<String, String> passwords = Files.readAllLines(file).stream().skip(1).map(l -> l.split(","))
                .collect(Collectors.toMap(c -> c[2], c -> c[3]));

        // mỗi căn có chủ hộ có đúng 1 tài khoản, đăng nhập được bằng mật khẩu ghi trong file
        assertEquals(42, accounts.size());
        assertEquals(42, accounts.stream().map(User::getApartment).distinct().count());
        for (User user : accounts) {
            String password = passwords.get(user.getUsername());
            assertTrue(new StrongPasswordValidator().isValid(password, null));
            assertTrue(encoder.matches(password, user.getPassword()));
            assertTrue(user.getUsername().matches("[a-z]+[0-9]{4}"), user.getUsername());
            assertEquals(user.getUsername() + ".bluemoon@gmail.com", user.getEmail());
            assertEquals(user.getApartment().getOwnerName(), user.getFullName());
        }
        assertEquals("nguyenducdat", DataSeeder.toAscii("Nguyễn Đức Đạt"));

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
