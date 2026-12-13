package com.bluemoon.backend.config;

import com.bluemoon.backend.entity.*;
import com.bluemoon.backend.enums.ApartmentStatus;
import com.bluemoon.backend.enums.CalculationMethod;
import com.bluemoon.backend.enums.ResidentStatus;
import com.bluemoon.backend.enums.Role;
import com.bluemoon.backend.enums.VehicleType;
import com.bluemoon.backend.repository.*;
import com.bluemoon.backend.service.BillService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

/**
 * Dữ liệu mẫu phần thu phí, chạy sau DataSeeder: kế toán, xe gửi, loại phí, đợt thu, hóa đơn, lịch sử nộp tiền.
 * Đợt thu gồm 2 tháng trước (gần như đã thu xong) và tháng hiện tại (đang thu dở).
 * Thu hộ điện / nước / Internet được tạo riêng khi DB chưa có đợt nào của các khoản này (kể cả DB cũ đã có dữ liệu).
 * Hóa đơn do chính BillService sinh ra nên số tiền luôn đúng công thức của ứng dụng.
 * Chỉ chạy khi DB chưa có đợt thu nào, nên không động vào dữ liệu thu phí đã có.
 * Tắt riêng phần này bằng BLUEMOON_SEED_FEES_ENABLED=false trong .env.
 */
@Slf4j
@Component
@Order(4)
@RequiredArgsConstructor
@ConditionalOnProperty(name = {"bluemoon.seed.enabled", "bluemoon.seed.fees-enabled"}, havingValue = "true", matchIfMissing = true)
public class FeeDataSeeder implements CommandLineRunner {

    private static final String[] MOTORBIKES = {"Honda Wave", "Honda Vision", "Honda Air Blade", "Honda SH", "Yamaha Exciter", "Yamaha Grande", "VinFast Evo"};
    private static final String[] CARS = {"Toyota Vios", "Hyundai Accent", "Mazda CX-5", "Kia Seltos", "Honda City", "VinFast VF 5", "VinFast VF 8"};
    private static final String[] PAY_NOTES = {"Chuyển khoản", "Tiền mặt", null};
    private static final BigDecimal SPLIT_FROM = new BigDecimal("500000");
    private static final BigDecimal ELECTRICITY_PRICE = new BigDecimal("3000");  // đ / kWh
    private static final BigDecimal WATER_PRICE = new BigDecimal("15000");       // đ / m3

    /** Thói quen nộp tiền của một hộ, giữ nguyên qua các đợt. */
    private enum Habit { ON_TIME, LATE, IN_DEBT }

    private final ApartmentRepository apartmentRepository;
    private final ResidentRepository residentRepository;
    private final UserRepository userRepository;
    private final VehicleRepository vehicleRepository;
    private final FeeTypeRepository feeTypeRepository;
    private final FeePeriodRepository feePeriodRepository;
    private final BillRepository billRepository;
    private final PaymentRepository paymentRepository;
    private final BillService billService;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        if (feePeriodRepository.count() == 0) {
            seedFees(accountant());
        }
        if (!feePeriodRepository.existsByFeeTypeCalculationMethod(CalculationMethod.UTILITY)) {
            seedUtilities(accountant());
        }
    }

    private void seedFees(User collector) {
        if (vehicleRepository.count() == 0) {
            seedVehicles();
        }

        Map<String, FeeType> feeTypes = feeTypeRepository.findAll().stream()
                .collect(Collectors.toMap(FeeType::getName, t -> t));
        FeeType service = feeType(feeTypes, "Phí dịch vụ", "Vệ sinh, bảo vệ, vận hành tòa nhà", CalculationMethod.PER_M2, "8000");
        FeeType management = feeType(feeTypes, "Phí quản lý", "Chi phí ban quản lý chung cư", CalculationMethod.PER_M2, "5000");
        FeeType charity = feeType(feeTypes, "Quỹ từ thiện", "Khoản tự nguyện, nộp bao nhiêu cũng được", CalculationMethod.VOLUNTARY, "0");

        LocalDate today = LocalDate.now();
        YearMonth thisMonth = YearMonth.from(today);
        for (int monthsAgo = 2; monthsAgo >= 0; monthsAgo--) {
            YearMonth month = thisMonth.minusMonths(monthsAgo);
            String name = String.format("Tháng %02d/%d", month.getMonthValue(), month.getYear());
            seedPeriod(service, name, month, monthsAgo, collector, today);
            seedPeriod(management, name, month, monthsAgo, collector, today);
            for (VehicleType type : VehicleType.values()) {
                FeeType parking = feeTypeRepository.findFirstByVehicleTypeOrderByIdAsc(type).orElse(null);
                if (parking != null) {
                    seedPeriod(parking, name, month, monthsAgo, collector, today);
                }
            }
            if (monthsAgo == 1) {
                seedPeriod(charity, "Ủng hộ đồng bào vùng lũ " + month.getYear(), month, monthsAgo, collector, today);
            } else if (monthsAgo == 0) {
                seedPeriod(charity, "Quà cho trẻ em khó khăn " + month.getYear(), month, monthsAgo, collector, today);
            }
        }
        log.info("FeeDataSeeder: {} xe, {} loại phí, {} đợt thu, {} hóa đơn, {} lần nộp tiền",
                vehicleRepository.count(), feeTypeRepository.count(), feePeriodRepository.count(),
                billRepository.count(), paymentRepository.count());
    }

    /** Người thu tiền. Mật khẩu ngẫu nhiên không ai biết: Admin đặt lại ở trang Tài khoản trước khi dùng. */
    private User accountant() {
        List<User> accountants = userRepository.search(Role.ACCOUNTANT, null, null);
        if (!accountants.isEmpty()) {
            return accountants.getFirst();
        }
        String username = "ketoan";
        for (int i = 2; userRepository.existsByUsername(username); i++) {
            username = "ketoan" + i;
        }
        User user = new User();
        user.setUsername(username);
        user.setFullName("Kế toán BlueMoon");
        user.setRole(Role.ACCOUNTANT);
        user.setEnabled(true);
        user.setPassword(passwordEncoder.encode(DataSeeder.randomPassword()));
        return userRepository.save(user);
    }

    // ------------------------------ Thu hộ điện, nước, Internet ------------------------------

    /**
     * 3 tháng gần nhất cho mỗi khoản thu hộ có trong danh mục. Điện / nước tính theo số người và diện tích,
     * Internet lấy đơn giá trọn gói của loại phí.
     */
    private void seedUtilities(User collector) {
        Map<Long, Long> members = residentRepository.findAll().stream()
                .filter(r -> r.getStatus() != ResidentStatus.TEMP_AWAY)
                .collect(Collectors.groupingBy(r -> r.getApartment().getId(), Collectors.counting()));
        LocalDate today = LocalDate.now();
        YearMonth thisMonth = YearMonth.from(today);
        int periods = 0;
        for (FeeType feeType : feeTypeRepository.findAll()) {
            if (feeType.getCalculationMethod() != CalculationMethod.UTILITY) {
                continue;
            }
            String name = feeType.getName().toLowerCase(Locale.ROOT);
            BigDecimal unit = name.contains("điện") ? ELECTRICITY_PRICE : name.contains("nước") ? WATER_PRICE : null;
            for (int monthsAgo = 2; monthsAgo >= 0; monthsAgo--) {
                YearMonth month = thisMonth.minusMonths(monthsAgo);
                String periodName = String.format("Tháng %02d/%d", month.getMonthValue(), month.getYear());
                if (feePeriodRepository.existsByFeeTypeIdAndNameAndDeletedAtIsNull(feeType.getId(), periodName)) {
                    continue;
                }
                periods++;
                seedPeriod(feeType, periodName, month, monthsAgo, collector, today, (bill, rnd) -> {
                    if (unit == null) {
                        return; // Internet: trọn gói theo đơn giá
                    }
                    long people = Math.max(1, members.getOrDefault(bill.getApartment().getId(), 1L));
                    int area = bill.getApartment().getArea().intValue();
                    long used = unit == ELECTRICITY_PRICE
                            ? people * 55 + area + rnd.nextInt(80)   // kWh
                            : people * 4 + rnd.nextInt(4);           // m3
                    bill.setQuantity(BigDecimal.valueOf(used));
                    bill.setAmountDue(unit.multiply(BigDecimal.valueOf(used)));
                    bill.setStatus(BillService.statusOf(bill));
                });
            }
        }
        if (periods > 0) {
            log.info("FeeDataSeeder: tạo {} đợt thu hộ điện / nước / Internet", periods);
        }
    }

    // ------------------------------ Xe gửi ------------------------------

    /** Chỉ căn đang có người ở mới có xe; số xe đang gửi không vượt quá số người lớn trong hộ (tính riêng xe máy, ô tô). */
    private void seedVehicles() {
        LocalDate adultBornBefore = LocalDate.now().minusYears(18);
        Map<Long, Long> adults = residentRepository.findAll().stream()
                .filter(r -> r.getStatus() != ResidentStatus.TEMP_AWAY)
                .filter(r -> r.getDob() != null && !r.getDob().isAfter(adultBornBefore))
                .collect(Collectors.groupingBy(r -> r.getApartment().getId(), Collectors.counting()));

        Set<String> plates = new HashSet<>();
        List<Vehicle> vehicles = new ArrayList<>();
        for (Apartment apartment : apartmentRepository.findAll()) {
            int drivers = adults.getOrDefault(apartment.getId(), 0L).intValue();
            if (apartment.getStatus() != ApartmentStatus.OCCUPIED || drivers == 0) {
                continue;
            }
            Random rnd = random(apartment, "vehicles");
            int motorbikes = Math.min(drivers, rnd.nextInt(4));
            for (int i = 0; i < motorbikes; i++) {
                vehicles.add(vehicle(rnd, apartment, VehicleType.MOTORBIKE, true, plates));
            }
            // Căn càng rộng càng dễ có ô tô
            if (rnd.nextInt(130) < apartment.getArea().intValue() - 30) {
                vehicles.add(vehicle(rnd, apartment, VehicleType.CAR, true, plates));
            }
            // Xe cũ đã ngừng gửi, không bị tính phí
            if (rnd.nextInt(10) == 0) {
                vehicles.add(vehicle(rnd, apartment, VehicleType.MOTORBIKE, false, plates));
            }
        }
        vehicleRepository.saveAll(vehicles);
    }

    private static Vehicle vehicle(Random rnd, Apartment apartment, VehicleType type, boolean active, Set<String> plates) {
        String plate;
        do {
            String series = type == VehicleType.CAR
                    ? "" + "AEFGHK".charAt(rnd.nextInt(6))
                    : "BCDEGH".charAt(rnd.nextInt(6)) + "" + (1 + rnd.nextInt(9));
            plate = String.format("%d%s-%03d.%02d", 29 + rnd.nextInt(2), series, rnd.nextInt(1000), rnd.nextInt(100));
        } while (!plates.add(plate));

        Vehicle vehicle = new Vehicle();
        vehicle.setApartment(apartment);
        vehicle.setLicensePlate(plate);
        vehicle.setVehicleType(type);
        vehicle.setBrand(pick(rnd, type == VehicleType.CAR ? CARS : MOTORBIKES));
        vehicle.setActive(active);
        return vehicle;
    }

    // ------------------------------ Đợt thu, hóa đơn, nộp tiền ------------------------------

    private FeeType feeType(Map<String, FeeType> existing, String name, String description, CalculationMethod method, String unitPrice) {
        if (existing.containsKey(name)) {
            return existing.get(name);
        }
        FeeType feeType = new FeeType();
        feeType.setName(name);
        feeType.setDescription(description);
        feeType.setCalculationMethod(method);
        feeType.setUnitPrice(new BigDecimal(unitPrice));
        feeType.setMandatory(method != CalculationMethod.VOLUNTARY);
        return feeTypeRepository.save(feeType);
    }

    private void seedPeriod(FeeType feeType, String name, YearMonth month, int monthsAgo, User collector, LocalDate today) {
        seedPeriod(feeType, name, month, monthsAgo, collector, today, (bill, rnd) -> { });
    }

    /** adjust: chỉnh số tiền từng hóa đơn trước khi sinh các lần nộp (dùng cho điện, nước). */
    private void seedPeriod(FeeType feeType, String name, YearMonth month, int monthsAgo, User collector, LocalDate today,
                            BiConsumer<Bill, Random> adjust) {
        FeePeriod period = new FeePeriod();
        period.setFeeType(feeType);
        period.setName(name);
        period.setUnitPrice(feeType.getUnitPrice());
        period.setStartDate(month.atDay(1));
        period.setEndDate(month.atEndOfMonth());
        feePeriodRepository.save(period);
        if (billService.generateBills(period) == 0) {
            feePeriodRepository.delete(period); // VD: không căn nào gửi ô tô
            return;
        }

        LocalDate lastDay = today.isBefore(period.getEndDate()) ? today : period.getEndDate();
        List<Payment> payments = new ArrayList<>();
        for (Bill bill : billRepository.search(period.getId(), null, null)) {
            Random rnd = random(bill.getApartment(), feeType.getName() + name);
            adjust.accept(bill, rnd);
            boolean vacant = bill.getApartment().getStatus() == ApartmentStatus.EMPTY;
            List<BigDecimal> amounts = bill.getAmountDue() == null
                    ? donation(rnd, vacant)
                    : installments(rnd, bill, vacant ? Habit.ON_TIME : habit(bill.getApartment()), vacant ? 1 : monthsAgo);
            if (amounts.isEmpty()) {
                continue;
            }
            // Các lần nộp xếp theo ngày tăng dần, nằm trong đợt thu và không ở tương lai
            int days = (int) ChronoUnit.DAYS.between(period.getStartDate(), lastDay) + 1;
            List<LocalDate> dates = amounts.stream()
                    .map(a -> period.getStartDate().plusDays(rnd.nextInt(days))).sorted().toList();
            for (int i = 0; i < amounts.size(); i++) {
                Payment payment = new Payment();
                payment.setBill(bill);
                payment.setAmountPaid(amounts.get(i));
                payment.setPaymentDate(dates.get(i));
                payment.setCollector(collector);
                payment.setNote(vacant ? "Chủ đầu tư nộp cho căn hộ trống" : pick(rnd, PAY_NOTES));
                payments.add(payment);
            }
            bill.setAmountPaid(amounts.stream().reduce(BigDecimal.ZERO, BigDecimal::add));
            bill.setStatus(BillService.statusOf(bill));
        }
        paymentRepository.saveAll(payments);
    }

    /** 70% hộ nộp đúng hạn, 20% hay nộp trễ, 10% đang nợ. */
    private static Habit habit(Apartment apartment) {
        int roll = random(apartment, "habit").nextInt(10);
        return roll < 7 ? Habit.ON_TIME : roll < 9 ? Habit.LATE : Habit.IN_DEBT;
    }

    /** Số tiền từng lần nộp của hóa đơn bắt buộc; danh sách rỗng = chưa nộp. */
    private static List<BigDecimal> installments(Random rnd, Bill bill, Habit habit, int monthsAgo) {
        boolean full = switch (habit) {
            case ON_TIME -> monthsAgo > 0 || rnd.nextInt(10) < 7;
            case LATE -> monthsAgo == 2;
            case IN_DEBT -> false;
        };
        BigDecimal due = bill.getAmountDue();
        if (full) {
            if (due.compareTo(SPLIT_FROM) < 0 || rnd.nextInt(5) != 0) {
                return List.of(due);
            }
            BigDecimal first = part(rnd, due);
            return List.of(first, due.subtract(first)); // nộp đủ qua 2 lần
        }
        boolean partial = switch (habit) {
            case ON_TIME -> false;
            case LATE -> monthsAgo == 1 || rnd.nextInt(3) == 0;
            case IN_DEBT -> monthsAgo == 2;
        };
        return partial ? List.of(part(rnd, due)) : List.of();
    }

    /** 30 - 70% số tiền phải nộp, làm tròn lên 10.000đ. */
    private static BigDecimal part(Random rnd, BigDecimal due) {
        return due.multiply(BigDecimal.valueOf(30 + rnd.nextInt(41))).movePointLeft(2)
                .divide(BigDecimal.valueOf(10_000), 0, RoundingMode.UP).multiply(BigDecimal.valueOf(10_000));
    }

    /** Khoản tự nguyện: khoảng 60% hộ đóng góp 50.000 - 500.000đ. */
    private static List<BigDecimal> donation(Random rnd, boolean vacant) {
        return vacant || rnd.nextInt(10) >= 6 ? List.of() : List.of(BigDecimal.valueOf(50_000L * (1 + rnd.nextInt(10))));
    }

    /** Ngẫu nhiên nhưng cố định theo căn hộ, nên lần nào tạo DB cũng ra giống nhau. */
    private static Random random(Apartment apartment, String purpose) {
        return new Random((apartment.getApartmentCode() + "/" + purpose).hashCode() * 2_654_435_761L);
    }

    private static String pick(Random rnd, String[] values) {
        return values[rnd.nextInt(values.length)];
    }
}
