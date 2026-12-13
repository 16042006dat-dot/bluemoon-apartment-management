package com.bluemoon.backend;

import com.bluemoon.backend.entity.User;
import com.bluemoon.backend.enums.Role;
import com.bluemoon.backend.exception.BadRequestException;
import com.bluemoon.backend.repository.UserRepository;
import com.bluemoon.backend.service.OtpService;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/**
 * Chạy cả ứng dụng với H2 (giả lập MySQL), dùng đúng schema.sql thật và ddl-auto=validate.
 * Không cần MySQL hay file .env. Mỗi test tự rollback dữ liệu.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:bluemoon;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.show-sql=false",
        "spring.mail.username=",
        "jwt.secret=only-for-automated-tests-0123456789abcdef",
        "bluemoon.seed.accounts-file=target/tai-khoan-mau-it.csv",
        "bluemoon.admin.username=admin",
        "bluemoon.admin.password=TestAdmin123",
        "bluemoon.admin.email=",
        "bluemoon.seed.enabled=true",
        "bluemoon.security.rate-limit.enabled=false",
        "bluemoon.storage.image-dir=target/test-images",
        "bluemoon.seed.fees-enabled=false"
})
@AutoConfigureMockMvc
@Transactional
class BlueMoonIntegrationTest {

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private EntityManager entityManager;
    @MockitoBean private OtpService otpService;

    /** Số căn có người ở trong dữ liệu mẫu (50 căn, 8 căn trống): chỉ căn này mới có hóa đơn. */
    private static final int OCCUPIED = 42;

    private String admin;

    @BeforeEach
    void loginAsAdmin() throws Exception {
        admin = login("admin", "TestAdmin123");
    }

    // ------------------------------ Dữ liệu khởi tạo ------------------------------

    @Test
    void seedsVehicleFeesApartmentsAndOwnerAccounts() throws Exception {
        String fees = ok("GET", "/api/admin/fee-types", null, admin);
        assertEquals(70000, number(fees, "$[?(@.name=='Phí gửi xe máy' && @.calculationMethod=='FIXED')].unitPrice"));
        assertEquals(1200000, number(fees, "$[?(@.name=='Phí gửi ô tô' && @.calculationMethod=='FIXED')].unitPrice"));

        assertEquals(50, size(ok("GET", "/api/admin/apartments", null, admin)));
        assertEquals(5, size(ok("GET", "/api/admin/apartments?floor=3", null, admin)));
        assertEquals(42, size(ok("GET", "/api/admin/users?role=USER", null, admin)), "mỗi căn có chủ hộ có 1 tài khoản");
    }

    @Test
    void seededOwnerCanLoginAndOnlySeesOwnApartment() throws Exception {
        String users = ok("GET", "/api/admin/users?role=USER", null, admin);
        int id = read(users, "$[0].id");
        String username = read(users, "$[0].username");
        String email = read(users, "$[0].email");
        String apartmentCode = read(users, "$[0].apartmentCode");
        assertTrue(email.endsWith("@gmail.com"));
        assertFalse(users.toLowerCase().contains("password"), "danh sách tài khoản không được chứa mật khẩu");

        String password = Files.readAllLines(Path.of("target/tai-khoan-mau-it.csv")).stream().map(l -> l.split(","))
                .filter(c -> c[2].equals(username)).reduce((a, b) -> b).orElseThrow()[3];
        String resident = login(username, password);

        String mine = read(ok("GET", "/api/user/my-apartment", null, resident), "$.apartmentCode");
        assertEquals(apartmentCode, mine);
        ok("GET", "/api/user/my-bills", null, resident);
        ok("GET", "/api/user/my-vehicles", null, resident);
        call(403, "GET", "/api/admin/apartments", null, resident);
        call(403, "GET", "/api/admin/bills", null, resident);
        call(403, "PUT", "/api/admin/users/" + id + "/password", "{\"newPassword\":\"NewPass123\"}", resident);
    }

    // ------------------------------ Thu phí ------------------------------

    @Test
    void periodGeneratesBillsThenPaymentsUpdateStatus() throws Exception {
        int feeType = createFeeType("Phí dịch vụ", "PER_M2", 7000);
        int period = createPeriod(feeType, "Tháng 12/2026");
        String bills = ok("GET", "/api/admin/bills?feePeriodId=" + period, null, admin);
        assertEquals(OCCUPIED, size(bills));

        int apartment = read(bills, "$[0].apartmentId");
        double area = number(ok("GET", "/api/admin/apartments/" + apartment, null, admin), "$.area");
        double due = number(bills, "$[0].amountDue");
        assertEquals(area * 7000, due, 0.01);

        String pay = payUrl(bills);
        assertEquals("PARTIAL", text(call(201, "POST", pay, "{\"amountPaid\":100000}", admin), "$.bill.status"));
        call(400, "POST", pay, "{\"amountPaid\":" + due + "}", admin);      // vượt số còn thiếu
        call(400, "POST", pay, "{\"amountPaid\":0}", admin);
        String paid = call(201, "POST", pay, "{\"amountPaid\":" + (due - 100000) + ",\"paymentDate\":\"2026-01-05\"}", admin);
        assertEquals("PAID", text(paid, "$.bill.status"));
        assertEquals(2, number(paid, "$.payments.length()"));
        assertNotNull(text(paid, "$.payments[0].collectorName"));
        call(409, "POST", pay, "{\"amountPaid\":1000}", admin);              // đã đóng đủ

        String stats = ok("GET", "/api/admin/statistics/contributions?feePeriodId=" + period, null, admin);
        assertEquals(OCCUPIED, number(stats, "$.totalBills"));
        assertEquals(1, number(stats, "$.paidBills"));
        assertEquals(due, number(stats, "$.totalCollected"), 0.01);
        assertEquals(Math.round(1000.0 / OCCUPIED) / 10.0, number(stats, "$.completionRate"), 0.001); // 1 hóa đơn đã đóng
        assertEquals(OCCUPIED - 1, number(stats, "$.unpaid.length()"));
        ok("GET", "/api/admin/statistics/export?feePeriodId=" + period, null, admin);

        call(409, "DELETE", "/api/admin/fee-periods/" + period, null, admin); // đã có người nộp
        call(409, "DELETE", "/api/admin/fee-types/" + feeType, null, admin);
        call(409, "DELETE", "/api/admin/apartments/" + apartment, null, admin);
    }

    @Test
    void vehicleFeeCountsActiveVehiclesTimesUnitPrice() throws Exception {
        String apartments = ok("GET", "/api/admin/apartments", null, admin);
        int first = read(apartments, "$[0].id");
        int second = read(apartments, "$[1].id");
        int third = read(apartments, "$[2].id");
        addVehicle(first, "29B1-111.11", "MOTORBIKE", true);
        addVehicle(first, "29B1-222.22", "MOTORBIKE", true);
        addVehicle(first, "29B1-333.33", "MOTORBIKE", false);
        addVehicle(first, "30A-444.44", "CAR", true);
        addVehicle(second, "29B1-555.55", "MOTORBIKE", true);

        String fees = ok("GET", "/api/admin/fee-types", null, admin);
        int period = createPeriod((int) number(fees, "$[?(@.vehicleType=='MOTORBIKE')].id"), "Tháng 12/2026");
        String bills = ok("GET", "/api/admin/bills?feePeriodId=" + period, null, admin);
        assertEquals(2, size(bills), "chỉ căn có xe mới có hóa đơn");
        assertEquals(140000, number(bills, "$[?(@.apartmentId==" + first + ")].amountDue"));
        assertEquals(70000, number(bills, "$[?(@.apartmentId==" + second + ")].amountDue"));

        int carPeriod = createPeriod((int) number(fees, "$[?(@.vehicleType=='CAR')].id"), "Tháng 12/2026");
        assertEquals(1200000, number(ok("GET", "/api/admin/bills?feePeriodId=" + carPeriod, null, admin), "$[0].amountDue"));

        // Xe mới gửi sau khi tạo đợt -> tự có hóa đơn, tạo hóa đơn còn thiếu không bị trùng
        addVehicle(third, "29B1-666.66", "MOTORBIKE", true);
        assertEquals(3, number(ok("POST", "/api/admin/fee-periods/" + period + "/bills", null, admin), "$.billCount"));
    }

    /** Căn hộ có 1 xe máy, đợt thu xe máy (và ô tô nếu withCar) của tháng này. Trả về {apartment, vehicle, motoPeriod, carPeriod}. */
    private int[] parkingSetup(String type, boolean withCar) throws Exception {
        String apartments = ok("GET", "/api/admin/apartments", null, admin);
        int apartment = read(apartments, "$[0].id");
        int vehicle = addVehicle(apartment, "29B1-111.11", type, true);
        addVehicle(read(apartments, "$[1].id"), "29B1-222.22", "MOTORBIKE", true);
        addVehicle(read(apartments, "$[1].id"), "30A-333.33", "CAR", true);
        return new int[]{apartment, vehicle, createPeriod(parkingFee("MOTORBIKE"), "Tháng này"),
                withCar ? createPeriod(parkingFee("CAR"), "Tháng này") : 0};
    }

    private int parkingFee(String type) throws Exception {
        return (int) number(ok("GET", "/api/admin/fee-types", null, admin), "$[?(@.vehicleType=='" + type + "')].id");
    }

    private String billsOf(int period, int apartment) throws Exception {
        return ok("GET", "/api/admin/bills?feePeriodId=" + period + "&apartmentId=" + apartment, null, admin);
    }

    private void saveVehicle(int[] s, String type, boolean active) throws Exception {
        ok("PUT", "/api/admin/vehicles/" + s[1], "{\"apartmentId\":%d,\"licensePlate\":\"29B1-111.11\",\"vehicleType\":\"%s\",\"active\":%b}"
                .formatted(s[0], type, active), admin);
    }

    private void assertBill(String bills, double due, double paid, String status, String note) {
        assertEquals(1, size(bills));
        assertEquals(due, number(bills, "$[0].amountDue"));
        assertEquals(paid, number(bills, "$[0].amountPaid"));
        assertEquals(due - paid, number(bills, "$[0].remaining"));
        assertEquals(status, text(bills, "$[0].status"));
        assertTrue(String.valueOf(text(bills, "$[0].note")).contains(note), text(bills, "$[0].note"));
    }

    @Test
    void unpaidParkingBillFollowsVehicleChanges() throws Exception {
        int[] s = parkingSetup("MOTORBIKE", true);
        int second = addVehicle(s[0], "29B1-444.44", "MOTORBIKE", true);
        assertBill(billsOf(s[2], s[0]), 140000, 0, "UNPAID", "Thêm xe 29B1-444.44");
        call(204, "DELETE", "/api/admin/vehicles/" + second, null, admin);
        assertBill(billsOf(s[2], s[0]), 70000, 0, "UNPAID", "Xóa xe 29B1-444.44");

        saveVehicle(s, "CAR", true); // chưa nộp tiền: chuyển hẳn sang hóa đơn ô tô
        assertEquals(0, size(billsOf(s[2], s[0])));
        assertBill(billsOf(s[3], s[0]), 1200000, 0, "UNPAID", "từ xe máy sang ô tô");
        saveVehicle(s, "CAR", false);
        assertEquals(0, size(billsOf(s[3], s[0])));
    }

    @Test
    void paidMotorbikeUpgradedToCarOnlyOwesDifference() throws Exception {
        int[] s = parkingSetup("MOTORBIKE", true);
        call(201, "POST", payUrl(billsOf(s[2], s[0])), "{\"amountPaid\":70000}", admin);

        saveVehicle(s, "CAR", true);
        assertBill(billsOf(s[2], s[0]), 1200000, 70000, "PARTIAL", "truy thu 1.130.000đ");
        assertEquals(0, size(billsOf(s[3], s[0])), "không bị tính thêm ở hóa đơn ô tô");
        ok("POST", "/api/admin/fee-periods/" + s[3] + "/bills", null, admin);
        assertEquals(0, size(billsOf(s[3], s[0])), "tạo hóa đơn còn thiếu cũng không tính trùng");

        // Nộp phần truy thu rồi đổi ngược lại: không hoàn tiền, đổi lên lại cũng không thu thêm
        call(201, "POST", payUrl(billsOf(s[2], s[0])), "{\"amountPaid\":1130000}", admin);
        saveVehicle(s, "MOTORBIKE", true);
        assertBill(billsOf(s[2], s[0]), 1200000, 1200000, "PAID", "không hoàn tiền");
        saveVehicle(s, "CAR", true);
        assertBill(billsOf(s[2], s[0]), 1200000, 1200000, "PAID", "");
    }

    @Test
    void upgradeIsNotChargedTwiceWhenCarPeriodIsCreatedLater() throws Exception {
        int[] s = parkingSetup("MOTORBIKE", false);
        call(201, "POST", payUrl(billsOf(s[2], s[0])), "{\"amountPaid\":70000}", admin);
        saveVehicle(s, "CAR", true);
        assertBill(billsOf(s[2], s[0]), 1200000, 70000, "PARTIAL", "truy thu");
        int carPeriod = createPeriod(parkingFee("CAR"), "Tháng này");
        assertEquals(0, size(billsOf(carPeriod, s[0])));
        // Xóa xe khi chưa nộp phần truy thu: bỏ truy thu, không hoàn 70.000đ đã nộp
        call(204, "DELETE", "/api/admin/vehicles/" + s[1], null, admin);
        assertBill(billsOf(s[2], s[0]), 70000, 70000, "PAID", "không hoàn tiền");
    }

    @Test
    void paidCarDowngradedOrDeletedIsNotRefunded() throws Exception {
        int[] s = parkingSetup("CAR", true);
        call(201, "POST", payUrl(billsOf(s[3], s[0])), "{\"amountPaid\":1200000}", admin);

        saveVehicle(s, "MOTORBIKE", true);
        assertBill(billsOf(s[3], s[0]), 1200000, 1200000, "PAID", "từ ô tô sang xe máy, không hoàn tiền");
        assertEquals(0, size(billsOf(s[2], s[0])), "đã nộp tiền ô tô thì không thu thêm tiền xe máy");

        call(204, "DELETE", "/api/admin/vehicles/" + s[1], null, admin);
        assertBill(billsOf(s[3], s[0]), 1200000, 1200000, "PAID", "Xóa xe 29B1-111.11, không hoàn tiền");
    }

    @Test
    void endedPeriodsAreNotTouchedByVehicleChanges() throws Exception {
        int[] s = parkingSetup("MOTORBIKE", false);
        int old = read(call(201, "POST", "/api/admin/fee-periods",
                "{\"feeTypeId\":%d,\"name\":\"Kỳ cũ\",\"startDate\":\"2020-01-01\",\"endDate\":\"2020-01-31\"}"
                        .formatted(parkingFee("MOTORBIKE")), admin), "$.id");
        call(204, "DELETE", "/api/admin/vehicles/" + s[1], null, admin);
        assertEquals(0, size(billsOf(s[2], s[0])));
        assertEquals(70000, number(billsOf(old, s[0]), "$[0].amountDue"));
    }

    @Test
    void voluntaryFeeOnlyCountsInTotalCollected() throws Exception {
        int fund = createPeriod(createFeeType("Quỹ", "VOLUNTARY", 0), "Đợt 1");
        call(201, "POST", payUrl(ok("GET", "/api/admin/bills?feePeriodId=" + fund, null, admin)), "{\"amountPaid\":50000}", admin);
        int fixed = createPeriod(createFeeType("Phí quản lý", "FIXED", 1000), "Đợt 1");
        call(201, "POST", payUrl(ok("GET", "/api/admin/bills?feePeriodId=" + fixed, null, admin)), "{\"amountPaid\":1000}", admin);

        String stats = ok("GET", "/api/admin/statistics/contributions", null, admin);
        assertEquals(OCCUPIED, number(stats, "$.totalBills"));
        assertEquals(Math.round(1000.0 / OCCUPIED) / 10.0, number(stats, "$.completionRate"), 0.001); // 1 hóa đơn đã đóng
        assertEquals(51000, number(stats, "$.totalCollected"));
        assertEquals(1000, number(stats, "$.requiredCollected"));
        assertEquals(50000, number(stats, "$.voluntaryCollected"));
        assertEquals((OCCUPIED - 1) * 1000, number(stats, "$.totalOutstanding"));
        String rate = "$.periods[?(@.feePeriodId==" + fund + ")].completionRate";
        assertNull(((List<?>) read(stats, rate)).getFirst());
    }

    @Test
    void voluntaryFeeHasNoAmountDueAndAcceptsManyPayments() throws Exception {
        int period = createPeriod(createFeeType("Quỹ từ thiện", "VOLUNTARY", 0), "Đợt 1");
        String bills = ok("GET", "/api/admin/bills?feePeriodId=" + period, null, admin);
        assertNull(text(bills, "$[0].amountDue"));
        String pay = payUrl(bills);
        assertEquals("PAID", text(call(201, "POST", pay, "{\"amountPaid\":50000}", admin), "$.bill.status"));
        assertEquals(80000, number(call(201, "POST", pay, "{\"amountPaid\":30000}", admin), "$.bill.amountPaid"));

        String other = "/api/admin/fee-periods/" + createPeriod(createFeeType("Phí quản lý", "FIXED", 50000), "Đợt 1");
        call(204, "DELETE", other, null, admin); // chưa ai nộp -> xóa được cùng hóa đơn
        call(404, "GET", other, null, admin);
    }

    // ------------------------------ Nhân khẩu ------------------------------

    @Test
    void residentChangesUpdateApartment() throws Exception {
        int id = read(call(201, "POST", "/api/admin/apartments",
                "{\"apartmentCode\":\"b0101\",\"floor\":1,\"area\":60}", admin), "$.id");
        String url = "/api/admin/apartments/" + id;
        int head = addResident(201, id, "Trần Văn B", "chủ hộ");
        int child = addResident(201, id, "Trần Văn C", "Con");
        String apartment = ok("GET", url, null, admin);
        assertEquals("B0101", text(apartment, "$.apartmentCode"));
        assertEquals(2, number(apartment, "$.numberOfMembers"));
        assertEquals("Trần Văn B", text(apartment, "$.ownerName"));
        assertEquals("OCCUPIED", text(apartment, "$.status"));
        assertEquals(2, number(apartment, "$.residents.length()"));

        call(204, "DELETE", "/api/admin/residents/" + child, null, admin);
        assertEquals(1, number(ok("GET", url, null, admin), "$.numberOfMembers"));
        call(204, "DELETE", "/api/admin/residents/" + head, null, admin);
        apartment = ok("GET", url, null, admin);
        assertEquals(0, number(apartment, "$.numberOfMembers"));
        assertNull(text(apartment, "$.ownerName"));
        assertEquals("EMPTY", text(apartment, "$.status"));

        // Sửa căn hộ không đổi được số nhân khẩu
        ok("PUT", url, "{\"apartmentCode\":\"B0101\",\"floor\":2,\"area\":61,\"numberOfMembers\":9}", admin);
        assertEquals(0, number(ok("GET", url, null, admin), "$.numberOfMembers"));

        addResident(201, id, "Trần Văn B", "Chủ hộ");
        addResident(409, id, "Người thứ hai", "Chủ hộ");
    }

    // ------------------------------ Mật khẩu và phân quyền ------------------------------

    @Test
    void onlyOwnerCanChangeResidentPassword() throws Exception {
        User user = newUser(Role.USER);
        String url = "/api/admin/users/" + user.getId() + "/password";
        String own = "/api/auth/password";
        String token = login(user.getUsername(), "OldPass123");

        call(400, "PUT", own, "{\"currentPassword\":\"sai\",\"newPassword\":\"NewPass123\"}", token);
        call(400, "PUT", own, "{\"currentPassword\":\"OldPass123\",\"newPassword\":\"short\"}", token);
        call(400, "PUT", own, "{\"currentPassword\":\"OldPass123\",\"newPassword\":\"OldPass123\"}", token);
        call(204, "PUT", own, "{\"currentPassword\":\"OldPass123\",\"newPassword\":\"NewPass123\"}", token);
        login(user.getUsername(), "NewPass123");

        // Admin không xem, không đổi được mật khẩu cư dân, chỉ khóa / mở khóa
        call(405, "GET", url, null, admin);
        call(400, "PUT", url, "{\"newPassword\":\"Reset12345\"}", admin);
        ok("PUT", "/api/admin/users/" + user.getId() + "/enabled", "{\"enabled\":false}", admin);
        call(401, "POST", "/api/auth/login", "{\"username\":\"%s\",\"password\":\"NewPass123\"}".formatted(user.getUsername()), null);
        ok("PUT", "/api/admin/users/" + user.getId() + "/enabled", "{\"enabled\":true}", admin);
        login(user.getUsername(), "NewPass123");
        call(401, "PUT", own, "{\"currentPassword\":\"a\",\"newPassword\":\"NewPass123\"}", null);
    }

    @Test
    void statisticsFilterByMonthAndFeeType() throws Exception {
        int service = createFeeType("Phí quản lý", "FIXED", 1000);
        int cleaning = createFeeType("Phí vệ sinh", "FIXED", 2000);
        createPeriod(service, "Tháng này");
        createPeriod(cleaning, "Tháng này");
        call(201, "POST", "/api/admin/fee-periods",
                "{\"feeTypeId\":%d,\"name\":\"Tháng 01/2020\",\"startDate\":\"2020-01-01\",\"endDate\":\"2020-01-31\"}".formatted(service), admin);

        String url = "/api/admin/statistics/contributions";
        assertEquals(3, number(ok("GET", url, null, admin), "$.periods.length()"));
        String january = ok("GET", url + "?month=2020-01", null, admin);
        assertEquals(OCCUPIED * 1000, number(january, "$.totalDue"));
        assertEquals("Tháng 01/2020", text(january, "$.periods[0].name"));
        assertEquals(2, number(ok("GET", url + "?feeTypeId=" + service, null, admin), "$.periods.length()"));
        String both = ok("GET", url + "?month=" + YearMonth.now() + "&feeTypeId=" + cleaning, null, admin);
        assertEquals(OCCUPIED * 2000, number(both, "$.totalDue"));
        assertEquals(0, number(ok("GET", url + "?month=2020-01&feeTypeId=" + cleaning, null, admin), "$.totalBills"));
        call(400, "GET", url + "?month=abc", null, admin);
        ok("GET", "/api/admin/statistics/export?month=2020-01&feeTypeId=" + service, null, admin);
    }

    // ------------------------------ Xóa mềm ------------------------------

    private void assertRows(String table, int total) {
        assertEquals(total, ((Number) entityManager.createNativeQuery("SELECT COUNT(*) FROM " + table).getSingleResult()).intValue(), table);
    }

    private static String billUrl(String bills, int index) {
        int id = read(bills, "$[" + index + "].id");
        return "/api/admin/bills/" + id;
    }

    @Test
    void deletedPeriodIsHiddenEverywhereAndCanBeRestored() throws Exception {
        int type = createFeeType("Phí quản lý", "FIXED", 1000);
        int period = createPeriod(type, "Tháng này");
        String url = "/api/admin/fee-periods/" + period;
        String bills = ok("GET", "/api/admin/bills?feePeriodId=" + period, null, admin);
        String first = billUrl(bills, 0);
        call(204, "DELETE", first, null, admin); // xóa riêng trước khi xóa đợt
        entityManager.createNativeQuery("UPDATE bills SET deleted_at = '2026-01-01 00:00:00' WHERE deleted_at IS NOT NULL").executeUpdate();
        call(204, "DELETE", url, null, admin);

        assertRows("fee_periods", 1);
        assertRows("bills", OCCUPIED);
        call(404, "GET", url, null, admin);
        call(404, "DELETE", url, null, admin);
        call(404, "POST", url + "/bills", null, admin);
        call(404, "POST", first + "/payments", "{\"amountPaid\":1000}", admin);
        call(404, "POST", billUrl(bills, 1) + "/payments", "{\"amountPaid\":1000}", admin);
        assertEquals(0, size(ok("GET", "/api/admin/fee-periods", null, admin)));
        assertEquals(0, size(ok("GET", "/api/admin/bills", null, admin)));
        String stats = ok("GET", "/api/admin/statistics/contributions", null, admin);
        assertEquals(0, number(stats, "$.totalBills"));
        assertEquals(0, number(stats, "$.periods.length()"));
        call(404, "GET", "/api/admin/statistics/export?feePeriodId=" + period, null, admin);
        call(409, "DELETE", "/api/admin/fee-types/" + type, null, admin);
        call(409, "POST", first + "/restore", null, admin); // đợt thu còn đang bị xóa

        String trash = ok("GET", "/api/admin/fee-periods?deleted=true", null, admin);
        assertEquals(1, size(trash));
        assertNotNull(text(trash, "$[0].deletedAt"));
        assertNotNull(text(trash, "$[0].deletedByName"));

        // Tạo lại được đợt cùng tên; khi đó không cho khôi phục trùng tên
        int again = createPeriod(type, "Tháng này");
        call(409, "POST", url + "/restore", null, admin);
        call(204, "DELETE", "/api/admin/fee-periods/" + again, null, admin);

        assertEquals(OCCUPIED - 1, number(ok("POST", url + "/restore", null, admin), "$.billCount"), "hóa đơn xóa riêng không tự quay lại");
        ok("POST", first + "/restore", null, admin);
        assertEquals(OCCUPIED, number(ok("GET", url, null, admin), "$.billCount"));
        call(404, "POST", url + "/restore", null, admin);
    }

    @Test
    void paidBillMustBeRefundedBeforeDeletingAndPaymentsAreKept() throws Exception {
        int period = createPeriod(createFeeType("Phí quản lý", "FIXED", 1000), "Tháng này");
        String list = "/api/admin/bills?feePeriodId=" + period;
        String bill = billUrl(ok("GET", list, null, admin), 0);
        call(201, "POST", bill + "/payments", "{\"amountPaid\":1000}", admin);
        call(409, "DELETE", bill, null, admin);
        call(409, "DELETE", "/api/admin/fee-periods/" + period, null, admin);

        call(400, "POST", bill + "/refunds", "{\"amount\":1001,\"reason\":\"Thu nhầm\"}", admin);
        call(400, "POST", bill + "/refunds", "{\"amount\":100,\"reason\":\" \"}", admin);
        assertEquals("PARTIAL", text(call(201, "POST", bill + "/refunds",
                "{\"amount\":400,\"reason\":\"Thu nhầm\"}", admin), "$.bill.status"));
        assertEquals(600, number(ok("GET", "/api/admin/statistics/contributions", null, admin), "$.totalCollected"));
        String refunded = call(201, "POST", bill + "/refunds", "{\"amount\":600,\"reason\":\"Thu nhầm\"}", admin);
        assertEquals("UNPAID", text(refunded, "$.bill.status"));
        assertEquals(1000, number(refunded, "$.payments[0].amountPaid"));
        assertEquals(-600, number(refunded, "$.payments[2].amountPaid"));

        call(204, "DELETE", bill, null, admin);
        assertRows("payments", 3);
        call(404, "POST", bill + "/payments", "{\"amountPaid\":1000}", admin);
        call(404, "POST", bill + "/refunds", "{\"amount\":1,\"reason\":\"x\"}", admin);
        assertEquals(OCCUPIED - 1, size(ok("GET", list, null, admin)));
        assertEquals(1, size(ok("GET", list + "&deleted=true", null, admin)));
        assertEquals(3, number(ok("GET", bill, null, admin), "$.payments.length()"), "vẫn tra được lịch sử thu tiền");

        // "Tạo hóa đơn còn thiếu" sinh hóa đơn mới thì không khôi phục trùng
        ok("POST", "/api/admin/fee-periods/" + period + "/bills", null, admin);
        call(409, "POST", bill + "/restore", null, admin);
    }

    @Test
    void deletedVehicleCanBeRestoredAndPlateReused() throws Exception {
        int[] s = parkingSetup("MOTORBIKE", false);
        String vehicle = "/api/admin/vehicles/" + s[1];
        call(204, "DELETE", vehicle, null, admin);
        assertRows("vehicles", 3);
        call(404, "GET", vehicle, null, admin);
        assertEquals(0, size(billsOf(s[2], s[0])));
        assertEquals(1, size(ok("GET", "/api/admin/vehicles?deleted=true", null, admin)));

        ok("POST", vehicle + "/restore", null, admin);
        assertBill(billsOf(s[2], s[0]), 70000, 0, "UNPAID", "Thêm xe 29B1-111.11");

        call(204, "DELETE", vehicle, null, admin);
        addVehicle(s[0], "29B1-111.11", "MOTORBIKE", true);
        call(409, "POST", vehicle + "/restore", null, admin);
    }

    @Test
    void deletedPaidVehicleIsRestoredWithoutChargingAgain() throws Exception {
        int[] s = parkingSetup("MOTORBIKE", true);
        String pay = payUrl(billsOf(s[2], s[0]));
        call(201, "POST", pay, "{\"amountPaid\":70000}", admin);
        saveVehicle(s, "CAR", true);
        call(201, "POST", pay, "{\"amountPaid\":1130000}", admin);
        call(204, "DELETE", "/api/admin/vehicles/" + s[1], null, admin);
        ok("POST", "/api/admin/vehicles/" + s[1] + "/restore", null, admin);
        assertBill(billsOf(s[2], s[0]), 1200000, 1200000, "PAID", "");
        assertEquals(0, size(billsOf(s[3], s[0])), "không tính thêm ở đợt ô tô");
    }

    @Test
    void deletingBillReleasesCoveredVehicleAndRestoreRecalculates() throws Exception {
        int[] s = parkingSetup("MOTORBIKE", true);
        String bill = billUrl(billsOf(s[2], s[0]), 0);
        call(201, "POST", bill + "/payments", "{\"amountPaid\":70000}", admin);
        saveVehicle(s, "CAR", true); // xe đang được tính trên hóa đơn xe máy
        call(201, "POST", bill + "/refunds", "{\"amount\":70000,\"reason\":\"Thu nhầm\"}", admin);
        call(204, "DELETE", bill, null, admin);
        assertNull(entityManager.createNativeQuery("SELECT covering_bill_id FROM vehicles WHERE id = " + s[1]).getSingleResult());

        ok("POST", "/api/admin/fee-periods/" + s[3] + "/bills", null, admin);
        assertEquals(1200000, number(billsOf(s[3], s[0]), "$[0].amountDue"), "xe được tính phí lại ở đợt ô tô");
        call(409, "POST", bill + "/restore", null, admin); // căn này không còn xe máy
        call(204, "DELETE", "/api/admin/fee-periods/" + s[3], null, admin);

        saveVehicle(s, "MOTORBIKE", true);
        call(204, "DELETE", billUrl(billsOf(s[2], s[0]), 0), null, admin);
        ok("POST", bill + "/restore", null, admin);
        assertEquals(70000, number(billsOf(s[2], s[0]), "$[0].amountDue"), "tính lại theo xe hiện tại, không phải 1.200.000đ cũ");
        assertEquals(1, number(ok("POST", "/api/admin/fee-periods/" + s[3] + "/restore", null, admin), "$.billCount"),
                "hóa đơn của căn không còn ô tô vẫn nằm ở mục đã xóa");
    }

    @Test
    void forgotPasswordResetsByOtp() throws Exception {
        User user = newUser(Role.USER);
        user.setEmail(user.getUsername() + "@example.com");
        userRepository.saveAndFlush(user);
        String reset = "/api/auth/forgot-password/reset";
        String body = "{\"email\":\" %s \",\"otp\":\"%s\",\"newPassword\":\"%s\"}";

        call(404, "POST", "/api/auth/forgot-password/send-otp", "{\"email\":\"khongco@example.com\"}", null);
        ok("POST", "/api/auth/forgot-password/send-otp", "{\"email\":\"" + user.getEmail().toUpperCase() + "\"}", null);
        verify(otpService).sendOtp(user.getEmail());

        doThrow(new BadRequestException("Mã OTP không đúng")).when(otpService).verifyOtp(user.getEmail(), "000000");
        call(400, "POST", reset, body.formatted(user.getEmail(), "000000", "NewPass123").replace(" ", ""), null);
        login(user.getUsername(), "OldPass123");
        ok("POST", reset, body.formatted(user.getEmail(), "123456", "NewPass123").replace(" ", ""), null);
        login(user.getUsername(), "NewPass123");
    }

    @Test
    void accountantOnlyAccessesFees() throws Exception {
        User accountant = newUser(Role.ACCOUNTANT);
        String token = login(accountant.getUsername(), "OldPass123");
        for (String path : List.of("fee-types", "fee-periods", "bills", "statistics/contributions")) {
            ok("GET", "/api/admin/" + path, null, token);
        }
        for (String path : List.of("users", "apartments", "vehicles", "residents")) {
            call(403, "GET", "/api/admin/" + path, null, token);
        }

        // Admin đặt lại được mật khẩu kế toán nhưng không đổi được của admin khác
        call(204, "PUT", "/api/admin/users/" + accountant.getId() + "/password", "{\"newPassword\":\"Reset12345\"}", admin);
        login(accountant.getUsername(), "Reset12345");
        Long adminId = userRepository.findByUsername("admin").orElseThrow().getId();
        call(400, "PUT", "/api/admin/users/" + adminId + "/password", "{\"newPassword\":\"NewPass123\"}", admin);
    }

    @Test
    void createUserValidatesEmailAndApartment() throws Exception {
        String body = "{\"username\":\"ketoan01\",\"password\":\"OldPass123\",\"email\":\"KT@gmail.com\",\"role\":\"%s\"}";
        call(400, "POST", "/api/admin/users", body.formatted("USER"), admin); // cư dân phải có căn hộ
        call(201, "POST", "/api/admin/users", body.formatted("ACCOUNTANT"), admin);
        call(400, "POST", "/api/admin/users",
                body.formatted("ACCOUNTANT").replace("ketoan01", "ketoan02"), admin); // trùng email
    }

    // ------------------------------ Hàm phụ ------------------------------

    private User newUser(Role role) {
        User user = new User();
        user.setUsername("test" + UUID.randomUUID().toString().substring(0, 8));
        user.setRole(role);
        user.setEnabled(true);
        user.setPassword(passwordEncoder.encode("OldPass123"));
        return userRepository.saveAndFlush(user);
    }

    private int createFeeType(String name, String method, int price) throws Exception {
        return read(call(201, "POST", "/api/admin/fee-types",
                "{\"name\":\"%s\",\"calculationMethod\":\"%s\",\"unitPrice\":%d}".formatted(name, method, price), admin), "$.id");
    }

    private int createPeriod(int feeTypeId, String name) throws Exception {
        return read(call(201, "POST", "/api/admin/fee-periods",
                "{\"feeTypeId\":%d,\"name\":\"%s\",\"startDate\":\"%s\",\"endDate\":\"%s\"}"
                        .formatted(feeTypeId, name, LocalDate.now().withDayOfMonth(1), LocalDate.now().plusMonths(1)), admin), "$.id");
    }

    private static String payUrl(String bills) {
        return "/api/admin/bills/" + (int) number(bills, "$[0].id") + "/payments";
    }

    private int addVehicle(int apartmentId, String plate, String type, boolean active) throws Exception {
        return read(call(201, "POST", "/api/admin/vehicles",
                "{\"apartmentId\":%d,\"licensePlate\":\"%s\",\"vehicleType\":\"%s\",\"active\":%b}"
                        .formatted(apartmentId, plate, type, active), admin), "$.id");
    }

    private int addResident(int status, int apartmentId, String name, String relation) throws Exception {
        String body = call(status, "POST", "/api/admin/residents",
                "{\"apartmentId\":%d,\"fullName\":\"%s\",\"relation\":\"%s\"}".formatted(apartmentId, name, relation), admin);
        return status == 201 ? (int) number(body, "$.id") : 0;
    }

    private String login(String username, String password) throws Exception {
        return read(ok("POST", "/api/auth/login",
                "{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password), null), "$.token");
    }

    private String ok(String method, String url, String body, String token) throws Exception {
        return call(200, method, url, body, token);
    }

    private String call(int expected, String method, String url, String body, String token) throws Exception {
        MockHttpServletRequestBuilder request = request(HttpMethod.valueOf(method), url);
        if (body != null) request.contentType(MediaType.APPLICATION_JSON).content(body);
        if (token != null) request.header("Authorization", "Bearer " + token);
        MockHttpServletResponse response = mvc.perform(request).andReturn().getResponse();
        String content = response.getContentAsString(StandardCharsets.UTF_8);
        assertEquals(expected, response.getStatus(), method + " " + url + " -> " + content + response.getErrorMessage());
        // Request thật là 1 transaction riêng: ghi xuống DB và xóa cache để test giống thực tế
        if (expected < 400) entityManager.flush();
        entityManager.clear();
        return content;
    }

    private static <T> T read(String json, String path) {
        return JsonPath.read(json, path);
    }

    private static String text(String json, String path) {
        Object value = JsonPath.read(json, path);
        return value == null ? null : value.toString();
    }

    /** Biểu thức lọc [?(...)] trả về danh sách: phải có đúng 1 phần tử. */
    private static double number(String json, String path) {
        Object value = JsonPath.read(json, path);
        if (value instanceof List<?> list) {
            assertEquals(1, list.size(), path);
            value = list.getFirst();
        }
        return ((Number) value).doubleValue();
    }

    private static int size(String json) {
        return JsonPath.read(json, "$.length()");
    }
}
