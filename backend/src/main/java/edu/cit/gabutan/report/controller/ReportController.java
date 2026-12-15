package edu.cit.gabutan.report.controller;

import edu.cit.gabutan.report.dto.CreateReportRequest;
import edu.cit.gabutan.report.dto.CreateReportResponse;
import edu.cit.gabutan.report.dto.ReportDetailResponse;
import edu.cit.gabutan.report.dto.ReportListResponse;
import edu.cit.gabutan.report.dto.AssignReportRequest;
import edu.cit.gabutan.report.dto.AssignReportResponse;
import edu.cit.gabutan.report.dto.UpdateReportStatusRequest;
import edu.cit.gabutan.report.dto.UpdateReportStatusResponse;
import edu.cit.gabutan.report.dto.ReportStatusHistoryResponse;
import edu.cit.gabutan.report.dto.MaintenancePersonnelResponse;
import edu.cit.gabutan.report.entity.ReportStatus;
import edu.cit.gabutan.report.dto.ReportProgressPhotoResponse;
import edu.cit.gabutan.report.service.ProgressPhotoService;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;
import org.springframework.web.bind.annotation.RequestParam;

import edu.cit.gabutan.report.dto.SupportingInformationRequest;
import edu.cit.gabutan.report.dto.SupportingInformationResponse;

import edu.cit.gabutan.report.dto.ReportStatisticsResponse;
import edu.cit.gabutan.report.service.ReportService;
import edu.cit.gabutan.report.service.ReportPhotoService;

import jakarta.validation.Valid;

import java.security.Principal;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;
    private final ReportPhotoService reportPhotoService;
    private final ProgressPhotoService progressPhotoService;

    public ReportController(
            ReportService reportService,
            ReportPhotoService reportPhotoService,
            ProgressPhotoService progressPhotoService) {

        this.reportService = reportService;
        this.reportPhotoService = reportPhotoService;
        this.progressPhotoService = progressPhotoService;
    }

    // Existing JSON report submission
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CreateReportResponse> createReport(
            @Valid @RequestBody CreateReportRequest request,
            Principal principal) {

        CreateReportResponse response =
                reportService.createReport(
                        principal.getName(),
                        request
                );

        return ResponseEntity.status(201).body(response);
    }

    // New multipart report submission with optional photo
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CreateReportResponse> createReportWithPhoto(
            @Valid @ModelAttribute CreateReportRequest request,
            @RequestParam(name = "photo", required = false)
                    MultipartFile photo,
            Principal principal) {

        CreateReportResponse response =
                reportService.createReport(
                        principal.getName(),
                        request,
                        photo
                );

        return ResponseEntity.status(201).body(response);
    }

    @GetMapping("/my")
    public ResponseEntity<List<ReportListResponse>> getMyReports(
            Principal principal) {

        return ResponseEntity.ok(
                reportService.getMyReports(principal.getName())
        );
    }

    @GetMapping
    public ResponseEntity<List<ReportListResponse>> getAllReportsForStaff(
        @RequestParam(required = false) Long categoryId,

        @RequestParam(required = false) ReportStatus status,

        @RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate fromDate,

        @RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate toDate,

        @RequestParam(required = false) Long assignedPersonnelId,

        Principal principal) {

    return ResponseEntity.ok(
            reportService.getAllReportsForStaff(
                    principal.getName(),
                    categoryId,
                    status,
                    fromDate,
                    toDate,
                    assignedPersonnelId
            )
    );
}

@GetMapping("/{reportId}/supporting-information")
public ResponseEntity<SupportingInformationResponse> getSupportingInformation(
        @PathVariable Long reportId,
        Principal principal) {

    return ResponseEntity.ok(
            reportService.getSupportingInformation(
                    principal.getName(),
                    reportId
            )
    );
}

@PutMapping("/{reportId}/supporting-information")
public ResponseEntity<SupportingInformationResponse> addSupportingInformation(
        @PathVariable Long reportId,
        @Valid @RequestBody SupportingInformationRequest request,
        Principal principal) {

    return ResponseEntity.ok(
            reportService.addSupportingInformation(
                    principal.getName(),
                    reportId,
                    request
            )
    );
}

    @GetMapping("/{reportId}")
    public ResponseEntity<ReportDetailResponse> getReportDetails(
            @PathVariable Long reportId,
            Principal principal) {

        return ResponseEntity.ok(
                reportService.getReportDetailsForStaff(
                        principal.getName(),
                        reportId
                )
        );
    }

    // Protected photo retrieval
    @GetMapping("/{reportId}/photo")
    public ResponseEntity<byte[]> getReportPhoto(
            @PathVariable Long reportId,
            Principal principal) {

        ReportPhotoService.PhotoContent photo =
                reportPhotoService.getPhoto(
                        principal.getName(),
                        reportId
                );

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(
                        photo.contentType()
                ))
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline()
                                .filename(
                                        photo.originalFileName(),
                                        StandardCharsets.UTF_8
                                )
                                .build()
                                .toString()
                )
                .header("X-Content-Type-Options", "nosniff")
                .cacheControl(CacheControl.noStore())
                .body(photo.bytes());
    }

    @PutMapping("/{reportId}/assign")
    public ResponseEntity<AssignReportResponse> assignReport(
            @PathVariable Long reportId,
            @Valid @RequestBody AssignReportRequest request,
            Principal principal) {

        return ResponseEntity.ok(
                reportService.assignReport(
                        principal.getName(),
                        reportId,
                        request
                )
        );
    }

    // Update report status with a progress photo
@PutMapping(
    value = "/{reportId}/status-with-photo",
    consumes = MediaType.MULTIPART_FORM_DATA_VALUE
)
public ResponseEntity<UpdateReportStatusResponse> updateStatusWithPhoto(
    @PathVariable Long reportId,
    @RequestParam("status") String status,
    @RequestParam("remarks") String remarks,
    @RequestParam(value = "photo", required = false)
            MultipartFile photo,
    Principal principal) {

ReportStatus parsedStatus;

try {
    parsedStatus = ReportStatus.valueOf(status.trim());
} catch (IllegalArgumentException ex) {
    throw new IllegalArgumentException("Invalid report status.");
}

UpdateReportStatusRequest request =
        new UpdateReportStatusRequest(parsedStatus, remarks);

return ResponseEntity.ok(
        reportService.updateReportStatus(
                principal.getName(),
                reportId,
                request,
                photo
        )
);
}

// Original JSON status-update endpoint
@PutMapping("/{reportId}/status")
public ResponseEntity<UpdateReportStatusResponse> updateReportStatus(
    @PathVariable Long reportId,
    @Valid @RequestBody UpdateReportStatusRequest request,
    Principal principal) {

return ResponseEntity.ok(
        reportService.updateReportStatus(
                principal.getName(),
                reportId,
                request
        )
);
}

    @GetMapping("/{reportId}/progress-photos")
public ResponseEntity<List<ReportProgressPhotoResponse>>
        getProgressPhotos(
                @PathVariable Long reportId,
                Principal principal) {

    return ResponseEntity.ok(
            progressPhotoService.getProgressPhotos(
                    principal.getName(),
                    reportId
            )
    );
}

@GetMapping("/{reportId}/progress-photos/{photoId}/content")
public ResponseEntity<byte[]> getProgressPhotoContent(
        @PathVariable Long reportId,
        @PathVariable Long photoId,
        Principal principal) {

    ProgressPhotoService.PhotoContent photo =
            progressPhotoService.getProgressPhoto(
                    principal.getName(),
                    reportId,
                    photoId
            );

    return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(photo.contentType()))
            .header(
                    HttpHeaders.CONTENT_DISPOSITION,
                    ContentDisposition.inline()
                            .filename(
                                    photo.originalFileName(),
                                    StandardCharsets.UTF_8
                            )
                            .build()
                            .toString()
            )
            .header("X-Content-Type-Options", "nosniff")
            .cacheControl(CacheControl.noStore())
            .body(photo.bytes());
}

    @GetMapping("/{reportId}/history")
    public ResponseEntity<List<ReportStatusHistoryResponse>>
            getReportStatusHistory(
                    @PathVariable Long reportId,
                    Principal principal) {

        return ResponseEntity.ok(
                reportService.getReportStatusHistory(
                        principal.getName(),
                        reportId
                )
        );
    }

    @GetMapping("/assigned")
    public ResponseEntity<List<ReportListResponse>> getAssignedReports(
            Principal principal) {

        return ResponseEntity.ok(
                reportService.getAssignedReports(principal.getName())
        );
    }
    @GetMapping("/statistics")
    public ResponseEntity<ReportStatisticsResponse> getReportStatistics(
        Principal principal) {

    return ResponseEntity.ok(
            reportService.getReportStatistics(
                    principal.getName()
            )
    );
    }

    @GetMapping("/maintenance-personnel")
    public ResponseEntity<List<MaintenancePersonnelResponse>>
            getMaintenancePersonnel(Principal principal) {

        return ResponseEntity.ok(
                reportService.getMaintenancePersonnel(
                        principal.getName()
                )
        );
    }
}