package edu.cit.gabutan.user.dto;

import edu.cit.gabutan.user.entity.UserRole;
import jakarta.validation.constraints.NotNull;

public record UpdateUserRoleRequest(
        @NotNull(message = "User role is required.")
        UserRole role
) {}