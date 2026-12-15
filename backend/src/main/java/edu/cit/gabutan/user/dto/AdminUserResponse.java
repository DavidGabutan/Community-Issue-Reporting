package edu.cit.gabutan.user.dto;

import edu.cit.gabutan.user.entity.UserRole;
import java.time.LocalDateTime;

public record AdminUserResponse(
        Long id,
        String fullName,
        String email,
        UserRole role,
        LocalDateTime createdAt
) {}