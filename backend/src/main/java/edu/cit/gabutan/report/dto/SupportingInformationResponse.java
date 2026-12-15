package edu.cit.gabutan.report.dto;

public record SupportingInformationResponse(
        Long reportId,
        String additionalInformation,
        String message
) {}