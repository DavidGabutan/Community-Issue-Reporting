package edu.cit.gabutan.report.dto;

import edu.cit.gabutan.report.entity.ReportStatus;
import java.time.LocalDateTime;

public record ReportStatusHistoryResponse(
        ReportStatus previousStatus,
        ReportStatus newStatus,
        String changedBy,
        String remarks,
        LocalDateTime changedAt
) {}