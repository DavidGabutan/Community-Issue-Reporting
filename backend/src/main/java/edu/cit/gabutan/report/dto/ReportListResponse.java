package edu.cit.gabutan.report.dto;

import edu.cit.gabutan.report.entity.ReportStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ReportListResponse(
        Long id,
        String referenceNumber,
        String title,
        String categoryName,
        ReportStatus status,
        LocalDateTime createdAt,
        BigDecimal latitude,
        BigDecimal longitude,
        String addressText
) {}