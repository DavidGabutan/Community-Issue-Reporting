package edu.cit.gabutan.report.dto;

import edu.cit.gabutan.report.entity.ReportStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ReportDetailResponse(
        Long id,
        String referenceNumber,
        String residentName,
        String residentEmail,
        String title,
        String description,
        String additionalInformation,
        String categoryName,
        ReportStatus status,
        String assignedPersonnel,
        String assignedBy,
        LocalDateTime assignedAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        BigDecimal latitude,
        BigDecimal longitude,
        String addressText
) {}