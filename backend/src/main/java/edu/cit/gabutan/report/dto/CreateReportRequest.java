package edu.cit.gabutan.report.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateReportRequest(

    @NotNull(message = "Please select an issue category.")
    @Positive(message = "Invalid category selection.")
    Long categoryId,

    @NotBlank(message = "Report title is required.")
    @Size(max = 150, message = "Title must not exceed 150 characters.")
    String title,

    @NotBlank(message = "Report description is required.")
    @Size(max = 5000, message = "Description must not exceed 5000 characters.")
    String description,

    @NotNull(message = "Latitude is required.")
    @DecimalMin(value = "-90.0", message = "Invalid latitude.")
    @DecimalMax(value = "90.0", message = "Invalid latitude.")
    BigDecimal latitude,

    @NotNull(message = "Longitude is required.")
    @DecimalMin(value = "-180.0", message = "Invalid longitude.")
    @DecimalMax(value = "180.0", message = "Invalid longitude.")
    BigDecimal longitude,

    @Size(max = 255, message = "Address must not exceed 255 characters.")
    String addressText

) {}
