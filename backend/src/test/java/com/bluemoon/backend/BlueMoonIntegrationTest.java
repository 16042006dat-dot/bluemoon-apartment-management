package com.bluemoon.backend;

import com.bluemoon.backend.entity.User;
import com.bluemoon.backend.enums.Role;
import com.bluemoon.backend.repository.UserRepository;
import com.bluemoon.backend.service.PasswordService;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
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
        "bluemoon.password-view.key=only-for-automated-tests-fedcba9876543210",
        "bluemoon.admin.username=admin",
        "bluemoon.admin.password=TestAdmin123",
        "bluemoon.admin.email=",
        "bluemoon.seed.enabled=true",
        "bluemoon.seed.fees-enabled=false"
})
@AutoConfigureMockMvc
@Transactional
class BlueMoonIntegrationTest {

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordService passwordService;
    @Autowired private EntityManager entityManager;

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

        String password = read(ok("GET", "/api/admin/users/" + id + "/password", null, admin), "$.password");
        String resident = login(username, password);

        String mine = read(ok("GET", "/api/user/my-apartment", null, resident), "$.apartmentCode");
        assertEquals(apartmentCode, mine);
        ok("GET", "/api/user/my-bills", null, resident);
        ok("GET", "/api/user/my-vehicles", null, resident);
        call(403, "GET", "/api/admin/apartments", null, resident);
        call(403, "GET", "/api/admin/bills", null, resident);
        call(403, "GET", "/api/admin/users/" + id + "/password", null, resident);
    }

    // ------------------------------ Thu phí ------------------------------

    @Test
    void periodGeneratesBillsThenPaymentsUpdateStatus() throws Exception {
        int feeType = createFeeType("Phí dịch vụ", "PER_M2", 7000);
        int period = createPeriod(feeType, "Tháng 12/2026");
        String bills = ok("GET", "/api/admin/bills?feePeriodId=" + period, null, admin);
        assertEquals(50, size(bills));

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
        assertEquals(50, number(stats, "$.totalBills"));
        assertEquals(1, number(stats, "$.paidBills"));
        assertEquals(due, number(stats, "$.totalCollected"), 0.01);
        assertEquals(2.0, number(stats, "$.completionRate"), 0.001);
        assertEquals(49, number(stats, "$.unpaid.length()"));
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

        // Xe mới gửi sau khi tạo đợt -> tạo thêm hóa đơn, không đụng hóa đơn cũ
        addVehicle(third, "29B1-666.66", "MOTORBIKE", true);
        String generate = "/api/admin/fee-periods/" + period + "/bills";
        assertEquals(3, number(ok("POST", generate, null, admin), "$.billCount"));
        assertEquals(3, number(ok("POST", generate, null, admin), "$.billCount"));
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
    void passwordChangeByUserAndByAdmin() throws Exception {
        User user = newUser(Role.USER);
        String url = "/api/admin/users/" + user.getId() + "/password";
        String own = "/api/auth/password";
        String token = login(user.getUsername(), "OldPass123");

        call(400, "PUT", own, "{\"currentPassword\":\"sai\",\"newPassword\":\"NewPass123\"}", token);
        call(400, "PUT", own, "{\"currentPassword\":\"OldPass123\",\"newPassword\":\"short\"}", token);
        call(400, "PUT", own, "{\"currentPassword\":\"OldPass123\",\"newPassword\":\"OldPass123\"}", token);
        call(204, "PUT", own, "{\"currentPassword\":\"OldPass123\",\"newPassword\":\"NewPass123\"}", token);
        login(user.getUsername(), "NewPass123");
        assertEquals("NewPass123", text(ok("GET", url, null, admin), "$.password"));

        call(204, "PUT", url, "{\"newPassword\":\"Reset12345\"}", admin);
        login(user.getUsername(), "Reset12345");
        assertEquals("Reset12345", text(ok("GET", url, null, admin), "$.password"));
        call(401, "PUT", own, "{\"currentPassword\":\"a\",\"newPassword\":\"NewPass123\"}", null);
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

        // Không xem được mật khẩu kế toán, không đổi được mật khẩu admin khác
        assertNull(accountant.getPasswordEncrypted());
        call(400, "GET", "/api/admin/users/" + accountant.getId() + "/password", null, admin);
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
        passwordService.setPassword(user, "OldPass123");
        return userRepository.saveAndFlush(user);
    }

    private int createFeeType(String name, String method, int price) throws Exception {
        return read(call(201, "POST", "/api/admin/fee-types",
                "{\"name\":\"%s\",\"calculationMethod\":\"%s\",\"unitPrice\":%d}".formatted(name, method, price), admin), "$.id");
    }

    private int createPeriod(int feeTypeId, String name) throws Exception {
        return read(call(201, "POST", "/api/admin/fee-periods",
                "{\"feeTypeId\":%d,\"name\":\"%s\",\"startDate\":\"2026-12-01\",\"endDate\":\"2026-12-31\"}"
                        .formatted(feeTypeId, name), admin), "$.id");
    }

    private static String payUrl(String bills) {
        return "/api/admin/bills/" + (int) number(bills, "$[0].id") + "/payments";
    }

    private void addVehicle(int apartmentId, String plate, String type, boolean active) throws Exception {
        call(201, "POST", "/api/admin/vehicles",
                "{\"apartmentId\":%d,\"licensePlate\":\"%s\",\"vehicleType\":\"%s\",\"active\":%b}"
                        .formatted(apartmentId, plate, type, active), admin);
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
