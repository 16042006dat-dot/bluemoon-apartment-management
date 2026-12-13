package com.bluemoon.backend.config;

import com.bluemoon.backend.entity.Apartment;
import com.bluemoon.backend.entity.Resident;
import com.bluemoon.backend.entity.User;
import com.bluemoon.backend.enums.ApartmentStatus;
import com.bluemoon.backend.enums.ResidentStatus;
import com.bluemoon.backend.enums.Role;
import com.bluemoon.backend.repository.ApartmentRepository;
import com.bluemoon.backend.repository.ResidentRepository;
import com.bluemoon.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.SecureRandom;
import java.text.Normalizer;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Tạo sẵn dữ liệu mẫu khi app khởi động: 10 tầng x 5 căn = 50 căn hộ.
 * Mã căn hộ dạng A{tầng 2 chữ số}{số căn 2 chữ số}, VD: A0101, A0505, A1005.
 * Phần lớn căn hộ có sẵn một hộ gia đình (chủ hộ, vợ/chồng, con, bố mẹ, có người tạm trú / tạm vắng),
 * một số căn để trống (căn 03 của các tầng chẵn và căn 05 của tầng 1, 5, 9).
 * Căn nào có chủ hộ thì tạo luôn 1 tài khoản cư dân, username / mật khẩu / gmail ngẫu nhiên.
 * DB chỉ lưu BCrypt nên mật khẩu ban đầu được ghi 1 lần duy nhất ra file SEED_ACCOUNTS_FILE
 * (đã bị .gitignore chặn) để giao cho cư dân; không ghi ra log.
 * Chỉ tạo những căn / hộ / tài khoản còn thiếu nên chạy lại nhiều lần không bị trùng;
 * dữ liệu sinh theo mã căn hộ nên lần nào chạy cũng ra giống nhau.
 * Tắt bằng bluemoon.seed.enabled=false trong application.properties / .env.
 */
@Slf4j
@Component
@Order(3)
@RequiredArgsConstructor
@ConditionalOnProperty(name = "bluemoon.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataSeeder implements CommandLineRunner {

    static final int TOTAL_FLOORS = 10;
    static final int APARTMENTS_PER_FLOOR = 5;

    /** Diện tích (m2) theo vị trí căn trên mỗi tầng: căn 01 ... căn 05. */
    private static final BigDecimal[] AREAS_BY_UNIT = {
            new BigDecimal("55.00"),
            new BigDecimal("68.50"),
            new BigDecimal("75.00"),
            new BigDecimal("92.00"),
            new BigDecimal("110.00")
    };

    private static final String[] LAST_NAMES = {
            "Nguyễn", "Trần", "Lê", "Phạm", "Hoàng", "Huỳnh", "Phan", "Vũ", "Võ", "Đặng", "Bùi", "Đỗ", "Hồ", "Ngô", "Dương"
    };
    private static final String[] MALE_MIDDLE = {"Văn", "Đức", "Minh", "Quốc", "Hữu", "Thành", "Gia"};
    private static final String[] FEMALE_MIDDLE = {"Thị", "Thu", "Ngọc", "Thanh", "Mai", "Kim", "Bảo"};
    private static final String[] MALE_NAMES = {
            "Anh", "Bình", "Cường", "Dũng", "Hải", "Hùng", "Khoa", "Long", "Nam", "Phong", "Quân", "Sơn", "Tuấn", "Việt"
    };
    private static final String[] FEMALE_NAMES = {
            "An", "Chi", "Dung", "Hà", "Hạnh", "Hương", "Lan", "Linh", "Mai", "Ngân", "Nhung", "Thảo", "Trang", "Yến"
    };
    private static final String[] MOBILE_PREFIXES = {"090", "091", "093", "096", "097", "098", "086", "088", "070", "035"};

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final ApartmentRepository apartmentRepository;
    private final ResidentRepository residentRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${bluemoon.seed.accounts-file:}")
    private String accountsFile = "";

    @Override
    @Transactional
    public void run(String... args) {
        Map<String, Apartment> existing = apartmentRepository.findAll().stream()
                .collect(Collectors.toMap(Apartment::getApartmentCode, Function.identity()));

        List<Apartment> created = new ArrayList<>();
        List<Apartment> seeded = new ArrayList<>();
        for (int floor = 1; floor <= TOTAL_FLOORS; floor++) {
            for (int unit = 1; unit <= APARTMENTS_PER_FLOOR; unit++) {
                String code = apartmentCode(floor, unit);
                Apartment apartment = existing.get(code);
                if (apartment == null) {
                    apartment = apartmentRepository.save(newApartment(code, floor, AREAS_BY_UNIT[unit - 1]));
                    created.add(apartment);
                }
                seeded.add(apartment);
            }
        }

        int households = 0;
        int residents = 0;
        for (Apartment apartment : seeded) {
            if (!shouldHaveHousehold(apartment) || residentRepository.existsByApartmentId(apartment.getId())) {
                continue;
            }
            residents += seedHousehold(apartment);
            households++;
        }

        int accounts = 0;
        if (accountsFile.isBlank()) {
            log.warn("DataSeeder: SEED_ACCOUNTS_FILE trống nên không tạo tài khoản chủ hộ (sẽ không ai biết mật khẩu)");
        } else {
            accounts = seedOwnerAccounts(seeded);
        }

        log.info("DataSeeder: {} tầng x {} căn = {} căn hộ (tạo mới {}), tạo {} hộ gia đình với {} nhân khẩu, {} tài khoản chủ hộ",
                TOTAL_FLOORS, APARTMENTS_PER_FLOOR, seeded.size(), created.size(), households, residents, accounts);
    }

    static String apartmentCode(int floor, int unit) {
        return String.format("A%02d%02d", floor, unit);
    }

    /** Căn được để trống làm dữ liệu mẫu: căn 03 tầng chẵn, căn 05 tầng 1, 5, 9 (8 căn trống / 50). */
    static boolean isVacantByDesign(int floor, int unit) {
        return (unit == 3 && floor % 2 == 0) || (unit == 5 && floor % 4 == 1);
    }

    /** Chỉ seed hộ cho căn chưa bị Admin sửa (vẫn trống, chưa có chủ hộ) và không thuộc nhóm để trống. */
    private static boolean shouldHaveHousehold(Apartment apartment) {
        int unit = Integer.parseInt(apartment.getApartmentCode().substring(3));
        return !isVacantByDesign(apartment.getFloor(), unit)
                && apartment.getStatus() == ApartmentStatus.EMPTY
                && apartment.getOwnerName() == null;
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

    /** Tạo 1 hộ gia đình cho căn hộ, trả về số nhân khẩu đã tạo. */
    private int seedHousehold(Apartment apartment) {
        Random rnd = new Random(apartment.getApartmentCode().hashCode());
        int year = LocalDate.now().getYear();
        String familyName = pick(rnd, LAST_NAMES);
        boolean headIsMale = rnd.nextInt(4) != 0;

        List<Resident> family = new ArrayList<>();
        int headAge = 30 + rnd.nextInt(36);
        family.add(person(rnd, apartment, familyName, headIsMale, year - headAge, Resident.HEAD_OF_HOUSEHOLD));

        // Vợ / chồng (90% hộ)
        if (rnd.nextInt(10) != 0) {
            family.add(person(rnd, apartment, pick(rnd, LAST_NAMES), !headIsMale,
                    year - (headAge - 3 + rnd.nextInt(7)), headIsMale ? "Vợ" : "Chồng"));
        }
        // Con: căn càng rộng càng nhiều con (0 - 3)
        int maxChildren = apartment.getArea().compareTo(new BigDecimal("70")) < 0 ? 2 : 4;
        int children = headAge < 28 ? 0 : rnd.nextInt(maxChildren);
        for (int i = 0; i < children; i++) {
            int childAge = Math.max(1, headAge - 24 - rnd.nextInt(10) - i * 2);
            family.add(person(rnd, apartment, familyName, rnd.nextBoolean(), year - childAge, "Con"));
        }
        // Bố / mẹ ở cùng (căn rộng, 1/3 hộ)
        if (apartment.getArea().compareTo(new BigDecimal("90")) > 0 && rnd.nextInt(3) == 0) {
            boolean father = rnd.nextBoolean();
            family.add(person(rnd, apartment, father ? familyName : pick(rnd, LAST_NAMES), father,
                    year - (headAge + 25 + rnd.nextInt(5)), father ? "Bố" : "Mẹ"));
        }
        // Người thuê ở tạm (tạm trú) - khoảng 1/5 hộ
        if (rnd.nextInt(5) == 0) {
            Resident tenant = person(rnd, apartment, pick(rnd, LAST_NAMES), rnd.nextBoolean(),
                    year - (19 + rnd.nextInt(8)), "Người thuê");
            tenant.setStatus(ResidentStatus.TEMP_RESIDENT);
            family.add(tenant);
        }
        // Một người đi vắng dài ngày (tạm vắng) - khoảng 1/6 hộ có từ 2 người
        if (family.size() >= 2 && rnd.nextInt(6) == 0) {
            family.get(family.size() - 1).setStatus(ResidentStatus.TEMP_AWAY);
        }
        residentRepository.saveAll(family);

        apartment.setOwnerName(family.get(0).getFullName());
        apartment.setPhoneNumber(pick(rnd, MOBILE_PREFIXES) + String.format("%07d", rnd.nextInt(10_000_000)));
        apartment.setNumberOfMembers((int) family.stream().filter(r -> r.getStatus() != ResidentStatus.TEMP_AWAY).count());
        apartment.setStatus(ApartmentStatus.OCCUPIED);
        apartmentRepository.save(apartment);
        return family.size();
    }

    /** Tạo tài khoản cho các chủ hộ chưa có; ghi file trước, ghi file lỗi thì không tạo (lần khởi động sau thử lại). */
    private int seedOwnerAccounts(List<Apartment> apartments) {
        List<User> accounts = new ArrayList<>();
        StringBuilder lines = new StringBuilder();
        for (Apartment apartment : apartments) {
            if (apartment.getOwnerName() == null || userRepository.existsByApartmentId(apartment.getId())) {
                continue;
            }
            String password = randomPassword();
            User user = newOwnerAccount(apartment, password);
            accounts.add(user);
            lines.append(String.join(",", apartment.getApartmentCode(), user.getFullName(),
                    user.getUsername(), password, user.getEmail())).append('\n');
        }
        if (accounts.isEmpty()) {
            return 0;
        }
        Path file = Path.of(accountsFile).toAbsolutePath();
        try {
            if (Files.notExists(file)) {
                Files.writeString(file, "\uFEFFCăn hộ,Chủ hộ,Tên đăng nhập,Mật khẩu ban đầu,Email\n"); // BOM để Excel đọc đúng tiếng Việt
            }
            Files.writeString(file, lines, StandardOpenOption.APPEND);
        } catch (IOException e) {
            log.error("DataSeeder: không ghi được {} nên chưa tạo tài khoản chủ hộ: {}", file, e.getMessage());
            return 0;
        }
        userRepository.saveAll(accounts);
        log.info("DataSeeder: tài khoản chủ hộ và mật khẩu ban đầu nằm trong {} (không gửi file này lên Git)", file);
        return accounts.size();
    }

    /** VD: nguyenvannam4821 / nguyenvannam4821.bluemoon@gmail.com / mật khẩu 10 ký tự. */
    private User newOwnerAccount(Apartment apartment, String password) {
        String base = toAscii(apartment.getOwnerName());
        String username;
        do {
            username = base + (1000 + SECURE_RANDOM.nextInt(9000));
        } while (userRepository.existsByUsername(username));

        User user = new User();
        user.setUsername(username);
        user.setFullName(apartment.getOwnerName());
        user.setEmail(username + ".bluemoon@gmail.com");
        user.setRole(Role.USER);
        user.setApartment(apartment);
        user.setEnabled(true);
        user.setPassword(passwordEncoder.encode(password));
        return user;
    }

    /** "Nguyễn Đức Nam" -> "nguyenducnam" (tối đa 40 ký tự). */
    static String toAscii(String name) {
        String ascii = Normalizer.normalize(name, Normalizer.Form.NFD)
                .replace('đ', 'd').replace('Đ', 'D')
                .replaceAll("[^a-zA-Z]", "")
                .toLowerCase(Locale.ROOT);
        return ascii.substring(0, Math.min(40, ascii.length()));
    }

    /** 8 chữ cái + 2 chữ số, bỏ các ký tự dễ nhầm (l, o, 0, 1...). */
    static String randomPassword() {
        StringBuilder password = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            String chars = i < 8 ? "abcdefghijkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ" : "23456789";
            password.append(chars.charAt(SECURE_RANDOM.nextInt(chars.length())));
        }
        return password.toString();
    }

    private static Resident person(Random rnd, Apartment apartment, String lastName, boolean male,
                                   int birthYear, String relation) {
        String fullName = lastName + " "
                + pick(rnd, male ? MALE_MIDDLE : FEMALE_MIDDLE) + " "
                + pick(rnd, male ? MALE_NAMES : FEMALE_NAMES);
        LocalDate dob = LocalDate.of(birthYear, 1 + rnd.nextInt(12), 1 + rnd.nextInt(28));

        Resident resident = new Resident();
        resident.setApartment(apartment);
        resident.setFullName(fullName);
        resident.setGender(male ? ExtraDataSeeder.MALE : ExtraDataSeeder.FEMALE);
        resident.setDob(dob);
        resident.setRelation(relation);
        resident.setStatus(ResidentStatus.RESIDENT);
        // Từ 14 tuổi mới có CCCD (12 số)
        if (dob.plusYears(14).isBefore(LocalDate.now())) {
            resident.setIdCard(String.format("%03d%09d", 1 + rnd.nextInt(96), rnd.nextInt(1_000_000_000)));
        }
        return resident;
    }

    private static String pick(Random rnd, String[] values) {
        return values[rnd.nextInt(values.length)];
    }
}
