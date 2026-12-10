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
        "bluemoon.password-view.key=only-for-automated-tests-fedcba9876543210",
        "bluemoon.admin.username=admin",
        "bluemoon.admin.password=TestAdmin123",
        "bluemoon.admin.email=",
        "bluemoon.seed.enabled=true",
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

    @Test
    void fillsEveryTableOnceOnly() {
        List<JpaRepository<?, Long>> tables =
                List.of(apartments, residents, users, vehicles, feeTypes, feePeriods, bills, payments);
        List<Long> counts = tables.stream().map(JpaRepository::count).toList();
        System.out.println("Seed (apartments, residents, users, vehicles, fee_types, fee_periods, bills, payments) = " + counts);
        System.out.println("Bills by status = " + bills.findAll().stream()
                .collect(Collectors.groupingBy(Bill::getStatus, Collectors.counting())));
        assertTrue(counts.stream().allMatch(c -> c > 0), counts.toString());
        assertEquals(5, feeTypes.count());
        assertEquals(14, feePeriods.count(), "4 loại phí x 3 tháng + 2 đợt từ thiện");

        dataSeeder.run();
        feeDataSeeder.run();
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
            long expected = type.getVehicleType() == null ? apartments.count()
                    : activeVehicles.keySet().stream().filter(k -> k.endsWith("/" + type.getVehicleType())).count();
            assertEquals(expected, periodBills.size(), type.getName());

            for (Bill bill : periodBills) {
                if (type.getCalculationMethod() == CalculationMethod.VOLUNTARY) {
                    assertNull(bill.getAmountDue());
                    assertEquals(0, bill.getRemaining().signum(), "khoản tự nguyện không có dư nợ");
                    continue;
                }
                BigDecimal quantity = type.getVehicleType() == null ? bill.getApartment().getArea()
                        : BigDecimal.valueOf(activeVehicles.get(bill.getApartment().getId() + "/" + type.getVehicleType()));
                assertEquals(0, quantity.multiply(period.getUnitPrice()).compareTo(bill.getAmountDue()));
            }
        }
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
