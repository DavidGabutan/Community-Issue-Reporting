package edu.cit.gabutan.user.dto;

import edu.cit.gabutan.user.entity.UserRole;

public record UserProfileResponse(
    Long id,
    String fullName,
    String email,
    UserRole role
) {}