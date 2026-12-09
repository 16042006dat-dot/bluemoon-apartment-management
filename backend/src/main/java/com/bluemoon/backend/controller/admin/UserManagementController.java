package com.bluemoon.backend.controller.admin;

import com.bluemoon.backend.dto.CreateUserRequest;
import com.bluemoon.backend.dto.UserResponse;
import com.bluemoon.backend.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * [ADMIN] API quản lý tài khoản: xem, tạo (Admin/cư dân), khóa/mở khóa.
 */
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class UserManagementController {

    private final UserService userService;

    public record EnabledRequest(boolean enabled) {}

    @GetMapping
    public List<UserResponse> getAll() {
        return userService.findAll();
    }

    @PostMapping
    public ResponseEntity<UserResponse> create(@Valid @RequestBody CreateUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.create(request));
    }

    @PutMapping("/{id}/enabled")
    public UserResponse setEnabled(@PathVariable Long id, @RequestBody EnabledRequest request,
                                   Authentication authentication) {
        return userService.setEnabled(id, request.enabled(), authentication.getName());
    }
}
