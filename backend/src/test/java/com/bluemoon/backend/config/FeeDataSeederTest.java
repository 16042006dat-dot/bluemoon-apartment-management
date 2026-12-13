package com.bluemoon.backend.config;

import com.bluemoon.backend.entity.*;
import com.bluemoon.backend.enums.*;
import com.bluemoon.backend.repository.*;
import com.bluemoon.backend.validation.LicensePlateValidator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/** Khởi động ứng dụng với DB rỗng (H2) rồi kiểm tra dữ liệu mẫu đủ bảng và đúng logic. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:bluemoonseed;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.show-sql=false",
        "spring.mail.username=",
        "jwt.secret=only-for-automated-tests-0123456789abcdef",
        "bluemoon.seed.accounts-file=target/tai-khoan-mau-seed.csv",
        "bluemoon.admin.username=admin",
        "bluemoon.admin.password=TestAdmin123",
        "bluemoon.admin.email=",
        "bluemoon.seed.enabled=true",
        "bluemoon.security.rate-limit.enabled=false",
        "bluemoon.storage.image-dir=target/test-images",
        "bluemoon.seed.fees-enabled=true"
})
@Transactional
class FeeDataSeederTest {

    @Autowired private ApartmentRepository apartments;
    @Autowired private ResidentRepository residents;
    @Autowired private UserRepository users;
    @Autowired private VehicleRepository vehicles;
    @Autowired private FeeTypeRepository feeTypes;
    @Autowired private FeePeriodRepository feePeriods;
    @Autowired private BillRepository bills;
    @Autowired private PaymentRepository payments;
    @Autowired private DataSeeder dataSeeder;
    @Autowired private FeeDataSeeder feeDataSeeder;
    @Autowired private ExtraDataSeeder extraDataSeeder;
    @Autowired private FeedbackRepository feedbacks;
    @Autowired private NotificationRepository notifications;
    @Autowired private ActivityLogRepository activityLogs;

    @Test
    void fillsEveryTableOnceOnly() {
        List<JpaRepository<?, Long>> tables =
                List.of(apartments, residents, users, vehicles, feeTypes, feePeriods, bills, payments, feedbacks, notifications, activityLogs);
        List<Long> counts = tables.stream().map(JpaRepository::count).toList();
        System.out.println("Seed (apartments, residents, users, vehicles, fee_types, fee_periods, bills, payments, feedbacks, notifications, activity_logs) = " + counts);
        System.out.println("Bills by status = " + bills.findAll().stream()
                .collect(Collectors.groupingBy(Bill::getStatus, Collectors.counting())));
        assertTrue(counts.stream().allMatch(c -> c > 0), counts.toString());
        assertEquals(8, feeTypes.count());
        assertEquals(23, feePeriods.count(), "7 loại phí x 3 tháng + 2 đợt từ thiện");

        dataSeeder.run();
        feeDataSeeder.run();
        extraDataSeeder.run();
        assertEquals(counts, tables.stream().map(JpaRepository::count).toList(), "khởi động lại không được tạo trùng");
    }

    @Test
    void accountsMatchApartments() {
        for (Apartment apartment : apartments.findAll()) {
            long accounts = users.findAll().stream()
                    .filter(u -> u.getApartment() != null && u.getApartment().getId().equals(apartment.getId())).count();
            assertEquals(apartment.getOwnerName() == null ? 0 : 1, accounts, apartment.getApartmentCode());
        }
        assertTrue(users.existsByRole(Role.ADMIN));
        assertTrue(users.existsByRole(Role.ACCOUNTANT));
    }

    @Test
    void vehiclesBelongToOccupiedApartments() {
        LicensePlateValidator plate = new LicensePlateValidator();
        for (Vehicle vehicle : vehicles.findAll()) {
            assertEquals(ApartmentStatus.OCCUPIED, vehicle.getApartment().getStatus());
            assertTrue(plate.isValid(vehicle.getLicensePlate(), null), vehicle.getLicensePlate());
        }
        assertTrue(vehicles.findAll().stream().anyMatch(v -> !v.getActive()), "có xe đã ngừng gửi");
    }

    @Test
    void billsFollowFeeRules() {
        Map<String, Long> activeVehicles = vehicles.findAll().stream().filter(Vehicle::getActive)
                .collect(Collectors.groupingBy(v -> v.getApartment().getId() + "/" + v.getVehicleType(), Collectors.counting()));

        for (FeePeriod period : feePeriods.findAll()) {
            FeeType type = period.getFeeType();
            List<Bill> periodBills = bills.search(period.getId(), null, null);
            long occupied = apartments.findAll().stream().filter(a -> a.getStatus() == ApartmentStatus.OCCUPIED).count();
            long expected = type.getVehicleType() == null ? occupied
                    : activeVehicles.keySet().stream().filter(k -> k.endsWith("/" + type.getVehicleType())).count();
            assertEquals(expected, periodBills.size(), type.getName());

            for (Bill bill : periodBills) {
                if (type.getCalculationMethod() == CalculationMethod.VOLUNTARY) {
                    assertNull(bill.getAmountDue());
                    assertEquals(0, bill.getRemaining().signum(), "khoản tự nguyện không có dư nợ");
                    continue;
                }
                if (type.getCalculationMethod() == CalculationMethod.UTILITY) {
                    assertTrue(bill.getAmountDue().signum() > 0, "điện / nước / Internet có số tiền cụ thể");
                    continue;
                }
                BigDecimal quantity = type.getVehicleType() == null ? bill.getApartment().getArea()
                        : BigDecimal.valueOf(activeVehicles.get(bill.getApartment().getId() + "/" + type.getVehicleType()));
                assertEquals(0, quantity.multiply(period.getUnitPrice()).compareTo(bill.getAmountDue()));
            }
        }
    }

    @Test
    void newColumnsAndTablesAreFilled() {
        for (Resident r : residents.findAll()) {
            assertNotNull(r.getGender(), r.getFullName());
            if (r.getStatus() != ResidentStatus.RESIDENT) {
                assertNotNull(r.getTempStartDate());
                assertTrue(r.getTempEndDate().isAfter(r.getTempStartDate()));
                assertNotNull(r.getTempNote());
            }
        }
        assertTrue(residents.findAll().stream().anyMatch(r -> r.getStatus() == ResidentStatus.TEMP_RESIDENT));
        assertTrue(residents.findAll().stream().anyMatch(r -> r.getStatus() == ResidentStatus.TEMP_AWAY));

        for (User u : users.findAll()) {
            if (u.getRole() == Role.USER) {
                assertNotNull(u.getIdCard(), u.getUsername());
                assertNotNull(u.getGender(), u.getUsername());
            }
        }
        List<String> avatars = users.findAll().stream().map(User::getAvatarUrl).filter(java.util.Objects::nonNull).toList();
        assertFalse(avatars.isEmpty());
        List<Bill> withProof = bills.findAll().stream().filter(b -> b.getPaymentProofUrl() != null).toList();
        assertFalse(withProof.isEmpty());
        assertTrue(withProof.stream().anyMatch(b -> b.getStatus() != BillStatus.PAID), "có ảnh chuyển khoản chờ xác nhận");
        for (String url : java.util.stream.Stream.concat(avatars.stream(), withProof.stream().map(Bill::getPaymentProofUrl)).toList()) {
            assertTrue(java.nio.file.Files.isRegularFile(java.nio.file.Path.of("target/test-images", url.substring("/images/".length()))), url);
        }

        assertTrue(feedbacks.countByStatus("PENDING") > 0);
        assertTrue(feedbacks.countByStatus("RESOLVED") > 0);
        assertTrue(notifications.findAll().stream().anyMatch(n -> n.getTitle().startsWith("Nhắc nộp")));
        assertTrue(activityLogs.existsByUsernameNot("system"));
        assertTrue(activityLogs.findAll().stream().allMatch(l -> !l.getCreatedAt().isAfter(java.time.LocalDateTime.now())));
    }

    @Test
    void paymentsMatchBills() {
        Map<Long, List<Payment>> byBill = payments.findAll().stream().collect(Collectors.groupingBy(p -> p.getBill().getId()));
        for (Bill bill : bills.findAll()) {
            List<Payment> paid = byBill.getOrDefault(bill.getId(), List.of());
            BigDecimal total = paid.stream().map(Payment::getAmountPaid).reduce(BigDecimal.ZERO, BigDecimal::add);
            assertEquals(0, total.compareTo(bill.getAmountPaid()), "tiền đã nộp = tổng các lần nộp");

            BillStatus expected = total.signum() == 0 ? BillStatus.UNPAID
                    : bill.getAmountDue() == null || total.compareTo(bill.getAmountDue()) == 0 ? BillStatus.PAID
                    : BillStatus.PARTIAL;
            assertEquals(expected, bill.getStatus());
            assertTrue(bill.getAmountDue() == null || total.compareTo(bill.getAmountDue()) <= 0, "không nộp thừa");

            for (Payment payment : paid) {
                assertTrue(payment.getAmountPaid().signum() > 0);
                assertFalse(payment.getPaymentDate().isAfter(LocalDate.now()));
                assertFalse(payment.getPaymentDate().isBefore(bill.getFeePeriod().getStartDate()));
                assertFalse(payment.getPaymentDate().isAfter(bill.getFeePeriod().getEndDate()));
                assertEquals(Role.ACCOUNTANT, payment.getCollector().getRole());
            }
        }
        assertEquals(3, bills.findAll().stream().map(Bill::getStatus).distinct().count(), "có đủ 3 trạng thái hóa đơn");
    }
}
