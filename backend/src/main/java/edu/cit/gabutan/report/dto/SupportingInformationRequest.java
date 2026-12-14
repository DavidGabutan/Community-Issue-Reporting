package edu.cit.gabutan.report.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SupportingInformationRequest(

    @NotBlank(message = "Supporting information is required.")
    @Size(
        max = 2000,
        message = "Supporting information must not exceed 2000 characters."
    )
    String additionalInformation

) {}