package edu.cit.gabutan.report.dto;

import edu.cit.gabutan.report.entity.ReportStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateReportStatusRequest(

        @NotNull(message = "New report status is required.")
        ReportStatus status,

        @Size(max = 2000, message = "Remarks cannot exceed 2000 characters.")
        String remarks

) {}