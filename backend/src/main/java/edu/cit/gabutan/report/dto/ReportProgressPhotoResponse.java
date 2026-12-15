package edu.cit.gabutan.report.dto;

import edu.cit.gabutan.report.entity.ReportStatus;

import java.time.LocalDateTime;

public record ReportProgressPhotoResponse(
        Long id,
        Long reportId,
        Long statusHistoryId,
        String uploadedBy,
        String originalFileName,
        String contentType,
        Long fileSize,
        ReportStatus status,
        String remarks,
        LocalDateTime uploadedAt
) {}