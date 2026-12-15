package edu.cit.gabutan.report.dto;

import java.util.List;

public record ReportStatisticsResponse(
        long totalReports,
        List<ReportStatusCountResponse> statusCounts,
        List<ReportCategoryCountResponse> categoryCounts
) {}