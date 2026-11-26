package edu.cit.gabutan.user.dto;

import edu.cit.gabutan.user.entity.UserRole;

public record LoginResponse(
    Long id,
    String fullName,
    String email,
    UserRole role,
    String token,
    String message
) {}