package com.bluemoon.backend.service;

import com.bluemoon.backend.dto.CreateUserRequest;
import com.bluemoon.backend.dto.UserResponse;
import com.bluemoon.backend.entity.Apartment;
import com.bluemoon.backend.entity.Payment;
import com.bluemoon.backend.entity.User;
import com.bluemoon.backend.enums.Role;
import com.bluemoon.backend.exception.BadRequestException;
import com.bluemoon.backend.exception.ConflictException;
import com.bluemoon.backend.exception.NotFoundException;
import com.bluemoon.backend.repository.PaymentRepository;
import com.bluemoon.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Quản lý tài khoản (cho Admin) và dữ liệu của chính cư dân (cho User).
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private static final int MIN_PASSWORD_LENGTH = 8;

    private final UserRepository userRepository;
    private final PaymentRepository paymentRepository;
    private final ApartmentService apartmentService;
    private final PasswordEncoder passwordEncoder;

    // ----------------------------- Cho ADMIN -----------------------------

    @Transactional(readOnly = true)
    public List<UserResponse> findAll() {
        return userRepository.findAll().stream().map(UserResponse::from).toList();
    }

    @Transactional
    public UserResponse create(CreateUserRequest request) {
        if (request.username() == null || request.username().isBlank()) {
            throw new BadRequestException("Tên đăng nhập không được để trống");
        }
        if (request.password() == null || request.password().length() < MIN_PASSWORD_LENGTH) {
            throw new BadRequestException("Mật khẩu phải có ít nhất " + MIN_PASSWORD_LENGTH + " ký tự");
        }
        String username = request.username().trim();
        if (userRepository.existsByUsername(username)) {
            throw new ConflictException("Tên đăng nhập đã tồn tại: " + username);
        }
        String email = request.email() == null || request.email().isBlank() ? null : request.email().trim();
        if (email != null && userRepository.existsByEmail(email)) {
            throw new ConflictException("Email đã được dùng: " + email);
        }

        Role role = request.role() == null ? Role.USER : request.role();
        Apartment apartment = null;
        if (role == Role.USER) {
            if (request.apartmentId() == null) {
                throw new BadRequestException("Tài khoản cư dân phải gắn với một căn hộ (apartmentId)");
            }
            apartment = apartmentService.findById(request.apartmentId());
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName());
        user.setEmail(email);
        user.setRole(role);
        user.setApartment(apartment);
        user.setEnabled(true);
        return UserResponse.from(userRepository.save(user));
    }

    /** Khóa / mở khóa tài khoản. Không cho tự khóa chính mình. */
    @Transactional
    public UserResponse setEnabled(Long id, boolean enabled, String currentUsername) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản id=" + id));
        if (!enabled && user.getUsername().equals(currentUsername)) {
            throw new BadRequestException("Không thể tự khóa tài khoản đang đăng nhập");
        }
        user.setEnabled(enabled);
        return UserResponse.from(userRepository.save(user));
    }

    // ----------------------------- Cho USER (cư dân) -----------------------------

    @Transactional(readOnly = true)
    public Apartment getMyApartment(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản: " + username));
        if (user.getApartment() == null) {
            throw new NotFoundException("Tài khoản chưa được gắn với căn hộ nào");
        }
        return user.getApartment();
    }

    @Transactional(readOnly = true)
    public List<Payment> getMyPayments(String username) {
        return paymentRepository.findByApartmentId(getMyApartment(username).getId());
    }
}
