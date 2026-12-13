package com.bluemoon.backend.service;

import com.bluemoon.backend.dto.apartment.ApartmentDetail;
import com.bluemoon.backend.dto.auth.ProfileUpdateRequest;
import com.bluemoon.backend.dto.bill.BillDetail;
import com.bluemoon.backend.dto.bill.BillFilter;
import com.bluemoon.backend.dto.bill.BillSummary;
import com.bluemoon.backend.dto.user.*;
import com.bluemoon.backend.dto.vehicle.VehicleFilter;
import com.bluemoon.backend.dto.vehicle.VehicleSummary;
import com.bluemoon.backend.entity.Resident;
import com.bluemoon.backend.entity.User;
import com.bluemoon.backend.enums.Role;
import com.bluemoon.backend.exception.BadRequestException;
import com.bluemoon.backend.exception.ConflictException;
import com.bluemoon.backend.exception.NotFoundException;
import com.bluemoon.backend.mapper.UserMapper;
import com.bluemoon.backend.repository.ResidentRepository;
import com.bluemoon.backend.repository.UserRepository;
import com.bluemoon.backend.util.SearchUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;
import java.util.Locale;

/** Quản lý tài khoản (cho Admin) và dữ liệu của chính cư dân (cho User). */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final ResidentRepository residentRepository;
    private final ApartmentService apartmentService;
    private final BillService billService;
    private final VehicleService vehicleService;
    private final PasswordEncoder passwordEncoder;
    private final OtpService otpService;
    private final FileStorageService fileStorageService;
    private final UserMapper mapper;
    private final ActivityLogService activityLogService;

    // ----------------------------- Cho ADMIN -----------------------------

    @Transactional(readOnly = true)
    public List<UserSummary> findAll(UserFilter filter) {
        return userRepository.search(filter.role(), filter.enabled(), SearchUtil.likePattern(filter.keyword()))
                .stream().map(mapper::toSummary).toList();
    }

    @Transactional(readOnly = true)
    public UserDetail getDetail(Long id) {
        return mapper.toDetail(findEntity(id));
    }

    @Transactional
    public UserDetail create(UserCreateRequest request) {
        String username = request.username().trim();
        if (userRepository.existsByUsername(username)) {
            throw new ConflictException("Tên đăng nhập đã tồn tại: " + username);
        }
        User user = new User();
        user.setUsername(username);
        user.setRole(request.role() == null ? Role.USER : request.role());
        user.setEnabled(true);
        applyProfile(user, request.fullName(), request.email(), request.apartmentId());
        user.setPassword(passwordEncoder.encode(request.password()));
        User saved = userRepository.save(user);
        activityLogService.record("CREATE", "USER", "Tạo tài khoản " + saved.getUsername() + " (" + saved.getRole() + ")");
        return mapper.toDetail(saved);
    }

    @Transactional
    public UserDetail update(Long id, UserUpdateRequest request) {
        User user = findEntity(id);
        applyProfile(user, request.fullName(), request.email(), request.apartmentId());
        return mapper.toDetail(user);
    }

    /** Khóa / mở khóa tài khoản. Không cho tự khóa chính mình. */
    @Transactional
    public UserSummary setEnabled(Long id, boolean enabled, String currentUsername) {
        User user = findEntity(id);
        if (!enabled && user.getUsername().equals(currentUsername)) {
            throw new BadRequestException("Không thể tự khóa tài khoản đang đăng nhập");
        }
        user.setEnabled(enabled);
        activityLogService.recordForUser(currentUsername, "UPDATE", "USER",
                (enabled ? "Mở khóa / duyệt" : "Khóa") + " tài khoản " + user.getUsername());
        return mapper.toSummary(user);
    }

    /** Chỉ đặt lại được mật khẩu nhân viên (kế toán). Cư dân và Admin tự đổi hoặc tự lấy lại qua email OTP. */
    @Transactional
    public void resetPassword(Long id, String newPassword, String adminUsername) {
        User user = findEntity(id);
        if (user.getRole() != Role.ACCOUNTANT) {
            throw new BadRequestException("Chỉ chủ tài khoản đổi được mật khẩu này: dùng Đổi mật khẩu hoặc Quên mật khẩu");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        log.info("Admin '{}' đã đổi mật khẩu của tài khoản '{}'", adminUsername, user.getUsername());
    }

    // ----------------------------- Cho mọi tài khoản -----------------------------

    /** Tự đổi mật khẩu: phải nhập đúng mật khẩu hiện tại. */
    @Transactional
    public void changeOwnPassword(String username, String currentPassword, String newPassword) {
        User user = findByUsername(username);
        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new BadRequestException("Mật khẩu hiện tại không đúng");
        }
        if (currentPassword.equals(newPassword)) {
            throw new BadRequestException("Mật khẩu mới phải khác mật khẩu hiện tại");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        activityLogService.recordForUser(username, "CHANGE_PASSWORD", "AUTH", "Đổi mật khẩu tài khoản");
    }

    /** Tự cập nhật họ tên, CCCD và giới tính; với cư dân tự đồng bộ CCCD & giới tính sang bảng nhân khẩu. */
    @Transactional
    public UserSummary updateOwnProfile(String username, ProfileUpdateRequest request) {
        User user = findByUsername(username);
        String newIdCard = SearchUtil.trimToNull(request.idCard());
        String newGender = SearchUtil.trimToNull(request.gender());

        if (user.getRole() == Role.USER) {
            Resident matched = findMatchingResident(user);
            if (matched != null) {
                if (newIdCard != null && residentRepository.existsByIdCardAndIdNot(newIdCard, matched.getId())) {
                    throw new ConflictException("Số CCCD/CMND đã tồn tại trong hệ thống: " + newIdCard);
                }
                matched.setIdCard(newIdCard);
                matched.setGender(newGender);
                residentRepository.save(matched);
            }
        }

        user.setFullName(SearchUtil.trimToNull(request.fullName()));
        user.setIdCard(newIdCard);
        user.setGender(newGender);
        userRepository.save(user);
        activityLogService.recordForUser(username, "UPDATE", "USER", "Cập nhật thông tin cá nhân");
        return toProfileSummary(user);
    }

    /** Tải ảnh đại diện mới lên thư mục image/avatars và lưu đường dẫn vào DB. */
    @Transactional
    public UserSummary uploadOwnAvatar(String username, MultipartFile file) {
        User user = findByUsername(username);
        String oldAvatar = user.getAvatarUrl();
        String newUrl = fileStorageService.storeImage(file, FileStorageService.AVATARS_FOLDER, "user_" + user.getId());
        user.setAvatarUrl(newUrl);
        userRepository.save(user);
        fileStorageService.deleteIfLocal(oldAvatar);
        activityLogService.recordForUser(username, "UPDATE", "USER", "Cập nhật ảnh đại diện");
        return toProfileSummary(user);
    }

    /** Xóa ảnh đại diện hiện tại khỏi thư mục image/avatars và DB. */
    @Transactional
    public UserSummary deleteOwnAvatar(String username) {
        User user = findByUsername(username);
        String oldAvatar = user.getAvatarUrl();
        user.setAvatarUrl(null);
        userRepository.save(user);
        fileStorageService.deleteIfLocal(oldAvatar);
        activityLogService.recordForUser(username, "UPDATE", "USER", "Xóa ảnh đại diện");
        return toProfileSummary(user);
    }

    /** Bước 1 đổi email: kiểm tra email mới hợp lệ, chưa trùng và gửi mã OTP tới email mới. */
    @Transactional(readOnly = true)
    public void sendChangeEmailOtp(String username, String rawEmail) {
        User user = findByUsername(username);
        String email = normalizeEmail(rawEmail);
        if (email.equalsIgnoreCase(user.getEmail())) {
            throw new BadRequestException("Email mới trùng với email hiện tại");
        }
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Email đã được tài khoản khác sử dụng: " + email);
        }
        otpService.sendOtp(email);
    }

    /** Bước 2 đổi email: xác thực mã OTP đã gửi tới email mới rồi lưu thay đổi. */
    @Transactional
    public UserSummary confirmChangeEmail(String username, String rawEmail, String otp) {
        User user = findByUsername(username);
        String email = normalizeEmail(rawEmail);
        if (email.equalsIgnoreCase(user.getEmail())) {
            throw new BadRequestException("Email mới trùng với email hiện tại");
        }
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Email đã được tài khoản khác sử dụng: " + email);
        }
        otpService.verifyOtp(email, otp);
        user.setEmail(email);
        userRepository.save(user);
        activityLogService.recordForUser(username, "UPDATE", "USER", "Đổi email cá nhân sang " + email);
        return toProfileSummary(user);
    }

    /**
     * Trả thông tin tài khoản kèm CCCD và giới tính đồng bộ với hồ sơ nhân khẩu (với cư dân).
     */
    @Transactional(readOnly = true)
    public UserSummary toProfileSummary(User user) {
        UserSummary base = mapper.toSummary(user);
        Resident matched = findMatchingResident(user);
        if (matched == null) {
            return base;
        }
        return new UserSummary(
                base.id(),
                base.username(),
                base.fullName(),
                base.email(),
                matched.getIdCard() != null ? matched.getIdCard() : base.idCard(),
                matched.getGender() != null ? matched.getGender() : base.gender(),
                base.avatarUrl(),
                base.role(),
                base.apartmentId(),
                base.apartmentCode(),
                base.enabled()
        );
    }

    private Resident findMatchingResident(User user) {
        if (user.getRole() != Role.USER || user.getApartment() == null) {
            return null;
        }
        List<Resident> members = residentRepository.findByApartmentIdOrderByIdAsc(user.getApartment().getId());
        if (members.isEmpty()) {
            return null;
        }
        return members.stream()
                .filter(r -> user.getFullName() != null && user.getFullName().equalsIgnoreCase(r.getFullName()))
                .findFirst()
                .orElseGet(() -> members.stream()
                        .filter(Resident::isHeadOfHousehold)
                        .findFirst()
                        .orElse(members.get(0)));
    }

    private static String normalizeEmail(String rawEmail) {
        String email = SearchUtil.trimToNull(rawEmail);
        if (email == null) {
            throw new BadRequestException("Vui lòng nhập email mới");
        }
        return email.toLowerCase(Locale.ROOT);
    }

    // ----------------------------- Cho USER (cư dân) -----------------------------

    @Transactional(readOnly = true)
    public ApartmentDetail getMyApartment(String username) {
        return apartmentService.getDetail(myApartmentId(username));
    }

    @Transactional(readOnly = true)
    public List<BillSummary> getMyBills(String username) {
        return billService.findAll(new BillFilter(null, myApartmentId(username), null, false));
    }

    /** Chi tiết lịch sử nộp tiền của 1 hóa đơn thuộc đúng căn hộ của cư dân đang đăng nhập. */
    @Transactional(readOnly = true)
    public BillDetail getMyBillDetail(String username, Long billId) {
        Long aptId = myApartmentId(username);
        BillDetail detail = billService.getDetail(billId);
        if (!aptId.equals(detail.bill().apartmentId()) || detail.bill().deletedAt() != null) {
            throw new NotFoundException("Không tìm thấy hóa đơn id=" + billId);
        }
        return detail;
    }

    /** Cư dân tải ảnh chứng từ đã chuyển khoản lên thư mục image/payment-proofs. */
    public BillSummary uploadMyBillProof(String username, Long billId, MultipartFile file, String note) {
        return billService.uploadPaymentProof(billId, myApartmentId(username), username, file, note);
    }

    @Transactional(readOnly = true)
    public List<VehicleSummary> getMyVehicles(String username) {
        return vehicleService.findAll(new VehicleFilter(myApartmentId(username), null, null, false));
    }

    // ------------------------------------------------------------------

    private Long myApartmentId(String username) {
        User user = findByUsername(username);
        if (user.getApartment() == null) {
            throw new NotFoundException("Tài khoản chưa được gắn với căn hộ nào");
        }
        return user.getApartment().getId();
    }

    private void applyProfile(User user, String fullName, String rawEmail, Long apartmentId) {
        String email = SearchUtil.trimToNull(rawEmail);
        email = email == null ? null : email.toLowerCase(Locale.ROOT);
        if (email != null && !email.equals(user.getEmail()) && userRepository.existsByEmail(email)) {
            throw new ConflictException("Email đã được dùng: " + email);
        }
        if (user.getRole() == Role.USER && apartmentId == null) {
            throw new BadRequestException("Tài khoản cư dân phải gắn với một căn hộ");
        }
        user.setFullName(SearchUtil.trimToNull(fullName));
        user.setEmail(email);
        user.setApartment(user.getRole() == Role.USER ? apartmentService.findEntity(apartmentId) : null);
    }

    private User findEntity(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản id=" + id));
    }

    private User findByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản: " + username));
    }
}
