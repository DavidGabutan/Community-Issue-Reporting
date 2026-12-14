package edu.cit.gabutan.report.dto;

public record ReportCategoryCountResponse(
        String categoryName,
        long count
) {}