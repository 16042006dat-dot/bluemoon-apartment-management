package com.bluemoon.backend.service;

import com.bluemoon.backend.dto.apartment.ApartmentDetail;
import com.bluemoon.backend.dto.bill.BillFilter;
import com.bluemoon.backend.dto.bill.BillSummary;
import com.bluemoon.backend.dto.user.*;
import com.bluemoon.backend.dto.vehicle.VehicleFilter;
import com.bluemoon.backend.dto.vehicle.VehicleSummary;
import com.bluemoon.backend.entity.User;
import com.bluemoon.backend.enums.Role;
import com.bluemoon.backend.exception.BadRequestException;
import com.bluemoon.backend.exception.ConflictException;
import com.bluemoon.backend.exception.NotFoundException;
import com.bluemoon.backend.mapper.UserMapper;
import com.bluemoon.backend.repository.UserRepository;
import com.bluemoon.backend.util.SearchUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Locale;

/** Quản lý tài khoản (cho Admin) và dữ liệu của chính cư dân (cho User). */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final ApartmentService apartmentService;
    private final BillService billService;
    private final VehicleService vehicleService;
    private final PasswordService passwordService;
    private final UserMapper mapper;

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
        passwordService.setPassword(user, request.password());
        return mapper.toDetail(userRepository.save(user));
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
        return mapper.toSummary(user);
    }

    /** Xem mật khẩu của 1 cư dân. Mỗi lần xem đều ghi log ai đã xem tài khoản nào. */
    @Transactional(readOnly = true)
    public PasswordResponse revealPassword(Long id, String adminUsername) {
        User user = findEntity(id);
        if (user.getRole() != Role.USER) {
            throw new BadRequestException("Chỉ xem được mật khẩu của tài khoản cư dân");
        }
        String password = passwordService.reveal(user);
        log.info("Admin '{}' đã xem mật khẩu của tài khoản '{}'", adminUsername, user.getUsername());
        return new PasswordResponse(password);
    }

    @Transactional
    public void resetPassword(Long id, String newPassword, String adminUsername) {
        User user = findEntity(id);
        if (user.getRole() == Role.ADMIN) {
            throw new BadRequestException("Mật khẩu Admin chỉ do chính người đó đổi, ở mục Đổi mật khẩu");
        }
        passwordService.setPassword(user, newPassword);
        log.info("Admin '{}' đã đổi mật khẩu của tài khoản '{}'", adminUsername, user.getUsername());
    }

    // ----------------------------- Cho mọi tài khoản -----------------------------

    /** Tự đổi mật khẩu: phải nhập đúng mật khẩu hiện tại. */
    @Transactional
    public void changeOwnPassword(String username, String currentPassword, String newPassword) {
        User user = findByUsername(username);
        if (!passwordService.matches(user, currentPassword)) {
            throw new BadRequestException("Mật khẩu hiện tại không đúng");
        }
        if (currentPassword.equals(newPassword)) {
            throw new BadRequestException("Mật khẩu mới phải khác mật khẩu hiện tại");
        }
        passwordService.setPassword(user, newPassword);
    }

    // ----------------------------- Cho USER (cư dân) -----------------------------

    @Transactional(readOnly = true)
    public ApartmentDetail getMyApartment(String username) {
        return apartmentService.getDetail(myApartmentId(username));
    }

    @Transactional(readOnly = true)
    public List<BillSummary> getMyBills(String username) {
        return billService.findAll(new BillFilter(null, myApartmentId(username), null));
    }

    @Transactional(readOnly = true)
    public List<VehicleSummary> getMyVehicles(String username) {
        return vehicleService.findAll(new VehicleFilter(myApartmentId(username), null, null));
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
