package edu.cit.gabutan.report.dto;

import edu.cit.gabutan.report.entity.ReportStatus;

import java.time.LocalDateTime;

public record AssignReportResponse(
        Long reportId,
        String referenceNumber,
        String assignedPersonnel,
        String assignedBy,
        ReportStatus status,
        LocalDateTime assignedAt,
        String message
) {}