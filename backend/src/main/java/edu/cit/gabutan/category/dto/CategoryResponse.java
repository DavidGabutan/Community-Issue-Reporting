package edu.cit.gabutan.category.dto;

import java.time.LocalDateTime;

public record CategoryResponse(
        Long id,
        String categoryName,
        String description,
        boolean active,
        LocalDateTime createdAt
) {}
