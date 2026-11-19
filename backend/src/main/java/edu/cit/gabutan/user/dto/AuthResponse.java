package edu.cit.gabutan.user.dto;

import edu.cit.gabutan.user.entity.UserRole;

public record AuthResponse(
    Long id,
    String fullName,
    String email,
    UserRole role,
    String message
) {}
