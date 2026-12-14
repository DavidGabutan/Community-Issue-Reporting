package edu.cit.gabutan.report.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AssignReportRequest(
        @NotNull(message = "Maintenance personnel ID is required.")
        @Positive(message = "Maintenance personnel ID must be positive.")
        Long maintenancePersonnelId
) {}