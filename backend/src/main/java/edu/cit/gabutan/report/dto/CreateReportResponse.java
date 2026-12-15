package edu.cit.gabutan.report.dto;

import edu.cit.gabutan.report.entity.ReportStatus;
import java.time.LocalDateTime;

public record CreateReportResponse(
    Long id,
    String referenceNumber,
    String title,
    String categoryName,
    ReportStatus status,
    LocalDateTime createdAt,
    String message
) {}
