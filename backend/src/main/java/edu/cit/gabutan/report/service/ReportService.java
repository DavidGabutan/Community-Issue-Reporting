package edu.cit.gabutan.report.service;

import edu.cit.gabutan.common.error.ResourceNotFoundException;
import edu.cit.gabutan.category.entity.IssueCategory;
import edu.cit.gabutan.category.repository.IssueCategoryRepository;
import edu.cit.gabutan.report.dto.CreateReportRequest;
import edu.cit.gabutan.report.dto.CreateReportResponse;
import edu.cit.gabutan.report.entity.IssueReport;
import edu.cit.gabutan.report.entity.ReportLocation;
import edu.cit.gabutan.report.repository.ReportLocationRepository;
import edu.cit.gabutan.report.repository.ReportRepository;
import edu.cit.gabutan.user.entity.User;
import edu.cit.gabutan.user.entity.UserRole;
import edu.cit.gabutan.user.repository.UserRepository;
import edu.cit.gabutan.report.dto.ReportDetailResponse;
import edu.cit.gabutan.report.dto.AssignReportRequest;
import edu.cit.gabutan.report.dto.AssignReportResponse;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.LocalTime;
import edu.cit.gabutan.report.entity.ReportStatus;
import edu.cit.gabutan.report.repository.ReportStatusHistoryRepository;
import edu.cit.gabutan.report.entity.ReportStatusHistory;
import edu.cit.gabutan.report.dto.UpdateReportStatusRequest;
import edu.cit.gabutan.report.dto.UpdateReportStatusResponse;
import edu.cit.gabutan.report.dto.ReportStatusHistoryResponse;
import edu.cit.gabutan.notification.service.NotificationService;
import edu.cit.gabutan.notification.entity.NotificationType;
import edu.cit.gabutan.user.service.EmailService;
import edu.cit.gabutan.notification.entity.Notification;
import edu.cit.gabutan.report.dto.MaintenancePersonnelResponse;
import org.springframework.web.multipart.MultipartFile;

import edu.cit.gabutan.report.dto.SupportingInformationRequest;
import edu.cit.gabutan.report.dto.SupportingInformationResponse;

import edu.cit.gabutan.report.dto.ReportStatisticsResponse;
import edu.cit.gabutan.report.dto.ReportStatusCountResponse;
import edu.cit.gabutan.report.dto.ReportCategoryCountResponse;

import java.util.EnumMap;
import java.util.Map;

import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import edu.cit.gabutan.report.dto.ReportListResponse;
import java.util.List;

@Service
public class ReportService {

    private final UserRepository userRepository;
    private final IssueCategoryRepository categoryRepository;
    private final ReportRepository reportRepository;
    private final ReportLocationRepository reportLocationRepository;
    private final ReportStatusHistoryRepository statusHistoryRepository;
    private final NotificationService notificationService;
    private final EmailService emailService;
    private final ReportPhotoService reportPhotoService;
    private final ProgressPhotoService progressPhotoService;

    public ReportService(
        UserRepository userRepository,
        IssueCategoryRepository categoryRepository,
        ReportRepository reportRepository,
        ReportLocationRepository reportLocationRepository,
        ReportStatusHistoryRepository statusHistoryRepository,
        NotificationService notificationService,
        EmailService emailService,
        ReportPhotoService reportPhotoService,
        ProgressPhotoService progressPhotoService) {

    this.userRepository = userRepository;
    this.categoryRepository = categoryRepository;
    this.reportRepository = reportRepository;
    this.reportLocationRepository = reportLocationRepository;
    this.statusHistoryRepository = statusHistoryRepository;
    this.notificationService = notificationService;
    this.emailService = emailService;
    this.reportPhotoService = reportPhotoService;
    this.progressPhotoService = progressPhotoService;
    }

    @Transactional
    public CreateReportResponse createReport(
        String email,
        CreateReportRequest request) {

    return createReportInternal(email, request, null);
    }

    @Transactional
    public CreateReportResponse createReport(
        String email,
        CreateReportRequest request,
        MultipartFile photo) {

    return createReportInternal(email, request, photo);
    }

    private CreateReportResponse createReportInternal(
        String email,
        CreateReportRequest request,
        MultipartFile photo) {

        User resident = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found."));

        if (resident.getRole() != UserRole.RESIDENT) {
            throw new AccessDeniedException(
                    "Only residents can submit reports.");
        }

        IssueCategory category = categoryRepository
                .findById(request.categoryId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Selected category does not exist."));

        if (!category.isActive()) {
            throw new IllegalArgumentException(
                    "Selected category is inactive.");
        }

        IssueReport report = new IssueReport();
        report.setResident(resident);
        report.setCategory(category);
        report.setTitle(request.title().trim());
        report.setDescription(request.description().trim());

        IssueReport savedReport = reportRepository.save(report);
        ReportStatusHistory history = new ReportStatusHistory();
        history.setReport(savedReport);
        history.setPreviousStatus(null);
        history.setNewStatus(savedReport.getStatus());
        history.setChangedBy(resident);
        history.setRemarks("Report submitted.");

        statusHistoryRepository.save(history);

        ReportLocation location = new ReportLocation();
        location.setReport(savedReport);
        location.setLatitude(request.latitude());
        location.setLongitude(request.longitude());

        if (request.addressText() != null) {
            location.setAddressText(request.addressText().trim());
        }

        reportLocationRepository.save(location);
        if (photo != null && !photo.isEmpty()) {
            reportPhotoService.attachPhoto(savedReport, photo);
        }
        notificationService.createInAppNotification(
            resident,
            savedReport,
            NotificationType.REPORT_SUBMITTED,
            "Your report " + savedReport.getReferenceNumber()
                    + " has been submitted successfully."
            );

        return new CreateReportResponse(
                savedReport.getId(),
                savedReport.getReferenceNumber(),
                savedReport.getTitle(),
                category.getCategoryName(),
                savedReport.getStatus(),
                savedReport.getCreatedAt(),
                "Report submitted successfully."
        );
    }
    @Transactional(readOnly = true)
    public List<ReportListResponse> getMyReports(String email) {

        User resident = userRepository.findByEmail(email)
            .orElseThrow(() ->
                    new ResourceNotFoundException("User not found."));

    if (resident.getRole() != UserRole.RESIDENT) {
        throw new AccessDeniedException(
                "Only residents can view their submitted reports.");
    }

    return reportRepository
            .findByResidentIdOrderByCreatedAtDesc(resident.getId())
            .stream()
            .map(report -> {
                ReportLocation location = reportLocationRepository
                        .findByReportId(report.getId())
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Report location not found."));

                return new ReportListResponse(
                        report.getId(),
                        report.getReferenceNumber(),
                        report.getTitle(),
                        report.getCategory().getCategoryName(),
                        report.getStatus(),
                        report.getCreatedAt(),
                        location.getLatitude(),
                        location.getLongitude(),
                        location.getAddressText()
                );
            })
            .toList();
    }
    @Transactional(readOnly = true)
public List<ReportListResponse> getAllReportsForStaff(String email) {
    return getAllReportsForStaff(
            email, null, null, null, null, null
    );
}
@Transactional(readOnly = true)
public List<ReportListResponse> getAllReportsForStaff(
        String email,
        Long categoryId,
        ReportStatus status,
        LocalDate fromDate,
        LocalDate toDate,
        Long assignedPersonnelId) {

    User staff = userRepository.findByEmail(email)
            .orElseThrow(() ->
                    new ResourceNotFoundException("User not found."));

    if (staff.getRole() != UserRole.BARANGAY_PERSONNEL
            && staff.getRole() != UserRole.ADMIN) {

        throw new AccessDeniedException(
                "Only barangay personnel or administrators can view all reports."
        );
    }

    if (fromDate != null && toDate != null
            && fromDate.isAfter(toDate)) {

        throw new IllegalArgumentException(
                "Start date cannot be later than end date."
        );
    }

    LocalDateTime startDate = fromDate == null
            ? null
            : fromDate.atStartOfDay();

    LocalDateTime endDate = toDate == null
            ? null
            : toDate.atTime(LocalTime.MAX);

    Specification<IssueReport> specification =
            (root, query, criteriaBuilder) -> {

        List<Predicate> predicates = new ArrayList<>();

        if (categoryId != null) {
            predicates.add(
                    criteriaBuilder.equal(
                            root.get("category").get("id"),
                            categoryId
                    )
            );
        }

        if (status != null) {
            predicates.add(
                    criteriaBuilder.equal(
                            root.get("status"),
                            status
                    )
            );
        }

        if (startDate != null) {
            predicates.add(
                    criteriaBuilder.greaterThanOrEqualTo(
                            root.<LocalDateTime>get("createdAt"),
                            startDate
                    )
            );
        }

        if (endDate != null) {
            predicates.add(
                    criteriaBuilder.lessThanOrEqualTo(
                            root.<LocalDateTime>get("createdAt"),
                            endDate
                    )
            );
        }

        if (assignedPersonnelId != null) {
            predicates.add(
                    criteriaBuilder.equal(
                            root.join("assignee", JoinType.INNER).get("id"),
                            assignedPersonnelId
                    )
            );
        }

        return criteriaBuilder.and(
                predicates.toArray(new Predicate[0])
        );
    };

    List<IssueReport> filteredReports = reportRepository.findAll(
            specification,
            Sort.by(Sort.Direction.DESC, "createdAt")
    );

    return filteredReports.stream()
            .map(report -> {

                ReportLocation location = reportLocationRepository
                        .findByReportId(report.getId())
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Report location not found."
                                ));

                return new ReportListResponse(
                        report.getId(),
                        report.getReferenceNumber(),
                        report.getTitle(),
                        report.getCategory().getCategoryName(),
                        report.getStatus(),
                        report.getCreatedAt(),
                        location.getLatitude(),
                        location.getLongitude(),
                        location.getAddressText()
                );
            })
            .toList();
}

@Transactional(readOnly = true)
public SupportingInformationResponse getSupportingInformation(
        String email,
        Long reportId) {

    User resident = userRepository.findByEmail(email)
            .orElseThrow(() ->
                    new ResourceNotFoundException("User not found."));

    if (resident.getRole() != UserRole.RESIDENT) {
        throw new AccessDeniedException(
                "Only residents can view their supporting information."
        );
    }

    IssueReport report = reportRepository.findById(reportId)
            .orElseThrow(() ->
                    new ResourceNotFoundException("Report not found."));

    if (!report.getResident().getId().equals(resident.getId())) {
        throw new AccessDeniedException(
                "You are not authorized to view this report."
        );
    }

    return new SupportingInformationResponse(
            report.getId(),
            report.getAdditionalInformation(),
            "Supporting information retrieved successfully."
    );
}

@Transactional
public SupportingInformationResponse addSupportingInformation(
        String email,
        Long reportId,
        SupportingInformationRequest request) {

    User resident = userRepository.findByEmail(email)
            .orElseThrow(() ->
                    new ResourceNotFoundException("User not found."));

    if (resident.getRole() != UserRole.RESIDENT) {
        throw new AccessDeniedException(
                "Only residents can add supporting information."
        );
    }

    IssueReport report = reportRepository.findById(reportId)
            .orElseThrow(() ->
                    new ResourceNotFoundException("Report not found."));

    if (!report.getResident().getId().equals(resident.getId())) {
        throw new AccessDeniedException(
                "You are not authorized to modify this report."
        );
    }

    if (report.getAssignee() != null
            || (report.getStatus() != ReportStatus.SUBMITTED
            && report.getStatus() != ReportStatus.UNDER_REVIEW)) {

        throw new IllegalArgumentException(
                "Supporting information can only be added before the report is assigned."
        );
    }

    report.setAdditionalInformation(
            request.additionalInformation().trim()
    );

    IssueReport savedReport = reportRepository.save(report);

    return new SupportingInformationResponse(
            savedReport.getId(),
            savedReport.getAdditionalInformation(),
            "Supporting information saved successfully."
    );
}

    @Transactional(readOnly = true)
    public ReportDetailResponse getReportDetailsForStaff(
        String email, Long reportId) {

        User staff = userRepository.findByEmail(email)
            .orElseThrow(() ->
                    new ResourceNotFoundException("User not found."));

        IssueReport report = reportRepository.findById(reportId)
            .orElseThrow(() ->
                    new ResourceNotFoundException("Report not found."));

    boolean isAdmin = staff.getRole() == UserRole.ADMIN;
    boolean isBarangayPersonnel =
            staff.getRole() == UserRole.BARANGAY_PERSONNEL;
    boolean isAssignedMaintenance =
            staff.getRole() == UserRole.MAINTENANCE_PERSONNEL
            && report.getAssignee() != null
            && report.getAssignee().getId().equals(staff.getId());

    if (!isAdmin && !isBarangayPersonnel && !isAssignedMaintenance) {
        throw new AccessDeniedException(
                "You are not authorized to view this report.");
    }

    ReportLocation location = reportLocationRepository
            .findByReportId(report.getId())
            .orElseThrow(() ->
                    new IllegalStateException("Report location not found."));

    String assignedPersonnel = report.getAssignee() != null
            ? report.getAssignee().getFullName()
            : null;
    String assignedBy = report.getAssignedBy() != null
            ? report.getAssignedBy().getFullName()
            : null;

        return new ReportDetailResponse(
                report.getId(),
                report.getReferenceNumber(),
                report.getResident().getFullName(),
                report.getResident().getEmail(),
                report.getTitle(),
                report.getDescription(),
                report.getAdditionalInformation(),
                report.getCategory().getCategoryName(),
                report.getStatus(),
                assignedPersonnel,
                assignedBy,
                report.getAssignedAt(),
                report.getCreatedAt(),
                report.getUpdatedAt(),
                location.getLatitude(),
                location.getLongitude(),
                location.getAddressText()
        );
    }
    @Transactional
    public AssignReportResponse assignReport(
        String email,
        Long reportId,
        AssignReportRequest request) {

        User staff = userRepository.findByEmail(email)
            .orElseThrow(() ->
                    new ResourceNotFoundException("User not found."));

    if (staff.getRole() != UserRole.BARANGAY_PERSONNEL
            && staff.getRole() != UserRole.ADMIN) {
        throw new AccessDeniedException(
                "Only barangay personnel or administrators can assign reports.");
    }

    IssueReport report = reportRepository.findById(reportId)
            .orElseThrow(() ->
                    new ResourceNotFoundException("Report not found."));

    User maintenancePersonnel = userRepository
            .findById(request.maintenancePersonnelId())
            .orElseThrow(() ->
                    new IllegalArgumentException(
                            "Maintenance personnel account not found."));

    if (maintenancePersonnel.getRole()
            != UserRole.MAINTENANCE_PERSONNEL) {
        throw new IllegalArgumentException(
                "The selected account is not maintenance personnel.");
    }

    if (report.getStatus() == ReportStatus.RESOLVED
            || report.getStatus() == ReportStatus.REJECTED_CLOSED) {
        throw new IllegalArgumentException(
                "Resolved or rejected reports cannot be assigned.");
    }

    LocalDateTime assignedAt = LocalDateTime.now();
    ReportStatus previousStatus = report.getStatus();
    report.setAssignee(maintenancePersonnel);
    report.setAssignedBy(staff);
    report.setAssignedAt(assignedAt);
    report.setStatus(ReportStatus.ASSIGNED);

    IssueReport savedReport = reportRepository.save(report);
    ReportStatusHistory history = new ReportStatusHistory();
    history.setReport(savedReport);
    history.setPreviousStatus(previousStatus);
    history.setNewStatus(savedReport.getStatus());
    history.setChangedBy(staff);
    history.setRemarks("Report assigned to " + maintenancePersonnel.getFullName() + ".");

        statusHistoryRepository.save(history);

        // Create in-app notification for assigned personnel
String assignmentMessage =
        "Report " + savedReport.getReferenceNumber()
        + " - " + savedReport.getTitle()
        + " has been assigned to you by "
        + staff.getFullName() + ".";

notificationService.createInAppNotification(
        maintenancePersonnel,
        savedReport,
        NotificationType.REPORT_ASSIGNED,
        assignmentMessage
);

// Create email notification record
Notification emailNotification =
        notificationService.createPendingEmailNotification(
                maintenancePersonnel,
                savedReport,
                NotificationType.REPORT_ASSIGNED,
                assignmentMessage
        );

// Send assignment email and record delivery result
try {
    emailService.sendReportAssignmentEmail(
            maintenancePersonnel.getEmail(),
            savedReport.getReferenceNumber(),
            savedReport.getTitle(),
            staff.getFullName()
    );

    notificationService.markEmailSent(
            emailNotification.getId()
    );

} catch (Exception ex) {

    String failureReason = ex.getMessage() != null
            ? ex.getMessage()
            : "Assignment email delivery failed.";

    notificationService.markEmailFailed(
            emailNotification.getId(),
            failureReason
    );
}

    return new AssignReportResponse(
            savedReport.getId(),
            savedReport.getReferenceNumber(),
            maintenancePersonnel.getFullName(),
            staff.getFullName(),
            savedReport.getStatus(),
            savedReport.getAssignedAt(),
            "Report assigned successfully."
        );
    }
    @Transactional
    public UpdateReportStatusResponse updateReportStatus(
        String email,
        Long reportId,
        UpdateReportStatusRequest request) {

    return updateReportStatus(email, reportId, request, null);
    }

    @Transactional
    public UpdateReportStatusResponse updateReportStatus(
        String email,
        Long reportId,
        UpdateReportStatusRequest request,
        MultipartFile progressPhoto) {

    User staff = userRepository.findByEmail(email)
            .orElseThrow(() ->
                    new ResourceNotFoundException("User not found."));

    IssueReport report = reportRepository.findById(reportId)
            .orElseThrow(() ->
                    new ResourceNotFoundException("Report not found."));

    boolean isBarangayPersonnel =
            staff.getRole() == UserRole.BARANGAY_PERSONNEL;

    boolean isAdmin = staff.getRole() == UserRole.ADMIN;

    boolean isAssignedMaintenance =
            staff.getRole() == UserRole.MAINTENANCE_PERSONNEL
            && report.getAssignee() != null
            && report.getAssignee().getId().equals(staff.getId());

    if (!isBarangayPersonnel && !isAdmin && !isAssignedMaintenance) {
        throw new AccessDeniedException(
                "You are not authorized to update this report.");
    }

    ReportStatus previousStatus = report.getStatus();
    ReportStatus newStatus = request.status();
    if (newStatus == ReportStatus.REJECTED_CLOSED
        && (request.remarks() == null
        || request.remarks().isBlank())) {

    throw new IllegalArgumentException(
        "A rejection reason is required."
    );
}

    if (previousStatus == newStatus) {
        throw new IllegalArgumentException(
                "The report already has this status.");
    }

    boolean validTransition = switch (previousStatus) {
        case SUBMITTED ->
                newStatus == ReportStatus.UNDER_REVIEW
                || newStatus == ReportStatus.REJECTED_CLOSED;
        case UNDER_REVIEW ->
                newStatus == ReportStatus.ASSIGNED
                || newStatus == ReportStatus.REJECTED_CLOSED;
        case ASSIGNED ->
                newStatus == ReportStatus.IN_PROGRESS
                || newStatus == ReportStatus.REJECTED_CLOSED;
        case IN_PROGRESS ->
                newStatus == ReportStatus.RESOLVED
                || newStatus == ReportStatus.REJECTED_CLOSED;
        case RESOLVED, REJECTED_CLOSED -> false;
    };

    if (!validTransition) {
        throw new IllegalArgumentException(
                "Invalid report status transition.");
    }

    if (isAssignedMaintenance
            && newStatus != ReportStatus.IN_PROGRESS
            && newStatus != ReportStatus.RESOLVED) {
        throw new AccessDeniedException(
                "Maintenance personnel can only update assigned reports to In Progress or Resolved.");
    }

    report.setStatus(newStatus);
    IssueReport savedReport = reportRepository.save(report);

    ReportStatusHistory history = new ReportStatusHistory();
    history.setReport(savedReport);
    history.setPreviousStatus(previousStatus);
    history.setNewStatus(newStatus);
    history.setChangedBy(staff);
    history.setRemarks(request.remarks());

    ReportStatusHistory savedHistory =
            statusHistoryRepository.save(history);
            if (progressPhoto != null && !progressPhoto.isEmpty()) {

                progressPhotoService.attachProgressPhoto(
                        savedReport,
                        savedHistory,
                        staff,
                        progressPhoto
                );
            }
            notificationService.createInAppNotification(
                savedReport.getResident(),
                savedReport,
                NotificationType.REPORT_STATUS_CHANGED,
                "Your report " + savedReport.getReferenceNumber()
                        + " status has been updated to "
                        + newStatus.name().replace("_", " ")
                        + "."
        );
            Notification emailNotification =
        notificationService.createPendingEmailNotification(
                savedReport.getResident(),
                savedReport,
                NotificationType.REPORT_STATUS_CHANGED,
                "Your report " + savedReport.getReferenceNumber()
                        + " status has been updated to "
                        + newStatus.name().replace("_", " ")
                        + "."
        );

    try {
        emailService.sendReportStatusUpdateEmail(
            savedReport.getResident().getEmail(),
            savedReport.getReferenceNumber(),
            savedReport.getTitle(),
            newStatus.name().replace("_", " "),
            request.remarks()
        );

        notificationService.markEmailSent(emailNotification.getId());

        } catch (Exception ex) {
        String failureReason = ex.getMessage() != null
            ? ex.getMessage()
            : "Email delivery failed.";

        notificationService.markEmailFailed(
            emailNotification.getId(),
            failureReason
        );
    }

    return new UpdateReportStatusResponse(
            savedReport.getId(),
            savedReport.getReferenceNumber(),
            previousStatus,
            newStatus,
            staff.getFullName(),
            savedHistory.getRemarks(),
            savedHistory.getChangedAt(),
            "Report status updated successfully."
        );
    }
    @Transactional(readOnly = true)
    public List<ReportStatusHistoryResponse> getReportStatusHistory(
        String email, Long reportId) {

    User user = userRepository.findByEmail(email)
            .orElseThrow(() ->
                    new ResourceNotFoundException("User not found."));

    IssueReport report = reportRepository.findById(reportId)
            .orElseThrow(() ->
                    new ResourceNotFoundException("Report not found."));

    boolean isOwner =
            user.getRole() == UserRole.RESIDENT
            && report.getResident().getId().equals(user.getId());

    boolean isBarangayPersonnel =
            user.getRole() == UserRole.BARANGAY_PERSONNEL;

    boolean isAdmin = user.getRole() == UserRole.ADMIN;

    boolean isAssignedMaintenance =
            user.getRole() == UserRole.MAINTENANCE_PERSONNEL
            && report.getAssignee() != null
            && report.getAssignee().getId().equals(user.getId());

    if (!isOwner && !isBarangayPersonnel
            && !isAdmin && !isAssignedMaintenance) {
        throw new AccessDeniedException(
                "You are not authorized to view this report history.");
    }

    return statusHistoryRepository
            .findByReport_IdOrderByChangedAtAsc(reportId)
            .stream()
            .map(history -> new ReportStatusHistoryResponse(
                    history.getPreviousStatus(),
                    history.getNewStatus(),
                    history.getChangedBy().getFullName(),
                    history.getRemarks(),
                    history.getChangedAt()
            ))
            .toList();
    }

    @Transactional(readOnly = true)
    public List<ReportListResponse> getAssignedReports(String email) {

    User maintenancePersonnel = userRepository.findByEmail(email)
            .orElseThrow(() ->
                    new ResourceNotFoundException("User not found."));

    if (maintenancePersonnel.getRole()
            != UserRole.MAINTENANCE_PERSONNEL) {
        throw new AccessDeniedException(
                "Only maintenance personnel can view assigned reports.");
    }

    return reportRepository
            .findByAssignee_IdOrderByCreatedAtDesc(
                    maintenancePersonnel.getId())
            .stream()
            .map(report -> {
                ReportLocation location = reportLocationRepository
                        .findByReportId(report.getId())
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Report location not found."));

                return new ReportListResponse(
                        report.getId(),
                        report.getReferenceNumber(),
                        report.getTitle(),
                        report.getCategory().getCategoryName(),
                        report.getStatus(),
                        report.getCreatedAt(),
                        location.getLatitude(),
                        location.getLongitude(),
                        location.getAddressText()
                );
            })
            .toList();
    }
    @Transactional(readOnly = true)
    public List<MaintenancePersonnelResponse> getMaintenancePersonnel(
        String email) {

        User requester = userRepository.findByEmail(email)
            .orElseThrow(() ->
                    new ResourceNotFoundException("User not found."));

    if (requester.getRole() != UserRole.BARANGAY_PERSONNEL
            && requester.getRole() != UserRole.ADMIN) {
        throw new AccessDeniedException(
                "Only barangay personnel or administrators can view maintenance personnel.");
    }

    return userRepository.findAll()
            .stream()
            .filter(user ->
                    user.getRole() == UserRole.MAINTENANCE_PERSONNEL)
            .map(user -> new MaintenancePersonnelResponse(
                    user.getId(),
                    user.getFullName(),
                    user.getEmail()
            ))
            .toList();
    }
    @Transactional(readOnly = true)
    public ReportStatisticsResponse getReportStatistics(String email) {

    User user = userRepository.findByEmail(email)
            .orElseThrow(() ->
                    new ResourceNotFoundException("User not found."));

    if (user.getRole() != UserRole.ADMIN
            && user.getRole() != UserRole.BARANGAY_PERSONNEL) {

        throw new AccessDeniedException(
                "Only administrators or barangay personnel can view report statistics."
        );
    }

    // Count reports by status, including statuses with zero reports.
    Map<ReportStatus, Long> statusMap =
            new EnumMap<>(ReportStatus.class);

    for (ReportStatus status : ReportStatus.values()) {
        statusMap.put(status, 0L);
    }

    for (Object[] row : reportRepository.countReportsByStatus()) {
        ReportStatus status = (ReportStatus) row[0];
        long count = ((Number) row[1]).longValue();

        statusMap.put(status, count);
    }

    List<ReportStatusCountResponse> statusCounts =
            statusMap.entrySet()
                    .stream()
                    .map(entry -> new ReportStatusCountResponse(
                            entry.getKey().name(),
                            entry.getValue()
                    ))
                    .toList();

    // Count reports by category.
    Map<String, Long> categoryMap = new java.util.HashMap<>();

    for (Object[] row : reportRepository.countReportsByCategory()) {
        categoryMap.put(
                (String) row[0],
                ((Number) row[1]).longValue()
        );
    }

    // Include categories even when they have zero reports.
        List<ReportCategoryCountResponse> categoryCounts =
            categoryRepository.findAll()
                    .stream()
                    .map(category -> new ReportCategoryCountResponse(
                            category.getCategoryName(),
                            categoryMap.getOrDefault(
                                    category.getCategoryName(),
                                    0L
                            )
                    ))
                    .toList();

        return new ReportStatisticsResponse(
            reportRepository.count(),
            statusCounts,
            categoryCounts
    );
    }
    
}