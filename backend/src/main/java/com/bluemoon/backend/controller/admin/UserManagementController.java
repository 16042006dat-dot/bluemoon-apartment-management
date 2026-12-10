package com.bluemoon.backend.controller.admin;

import com.bluemoon.backend.dto.user.*;
import com.bluemoon.backend.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import java.util.List;

/** [ADMIN] API quản lý tài khoản: xem, tạo, sửa, khóa / mở khóa, xem và đổi mật khẩu. */
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class UserManagementController {

    private final UserService userService;

    public record EnabledRequest(boolean enabled) {}

    @GetMapping
    public List<UserSummary> getAll(UserFilter filter) {
        return userService.findAll(filter);
    }

    @GetMapping("/{id}")
    public UserDetail getDetail(@PathVariable Long id) {
        return userService.getDetail(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserDetail create(@Valid @RequestBody UserCreateRequest request) {
        return userService.create(request);
    }

    @PutMapping("/{id}")
    public UserDetail update(@PathVariable Long id, @Valid @RequestBody UserUpdateRequest request) {
        return userService.update(id, request);
    }

    @PutMapping("/{id}/enabled")
    public UserSummary setEnabled(@PathVariable Long id, @RequestBody EnabledRequest request,
                                  Authentication authentication) {
        return userService.setEnabled(id, request.enabled(), authentication.getName());
    }

    /** Chỉ gọi khi Admin bấm "Xem mật khẩu" của đúng tài khoản đó. */
    @GetMapping("/{id}/password")
    public PasswordResponse revealPassword(@PathVariable Long id, Authentication authentication) {
        return userService.revealPassword(id, authentication.getName());
    }

    @PutMapping("/{id}/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@PathVariable Long id, @Valid @RequestBody ResetPasswordRequest request,
                              Authentication authentication) {
        userService.resetPassword(id, request.newPassword(), authentication.getName());
    }
}
