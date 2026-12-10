package com.bluemoon.backend.dto.user;

import com.bluemoon.backend.enums.Role;
import java.time.LocalDateTime;

public record UserDetail(
        Long id,
        String username,
        String fullName,
        String email,
        Role role,
        Long apartmentId,
        String apartmentCode,
        boolean enabled,
        LocalDateTime createdAt
) {}
