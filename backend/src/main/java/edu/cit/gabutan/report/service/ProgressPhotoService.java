package edu.cit.gabutan.report.service;

import edu.cit.gabutan.common.error.ResourceNotFoundException;
import edu.cit.gabutan.report.dto.ReportProgressPhotoResponse;
import edu.cit.gabutan.report.entity.IssueReport;
import edu.cit.gabutan.report.entity.ReportProgressPhoto;
import edu.cit.gabutan.report.entity.ReportStatusHistory;
import edu.cit.gabutan.report.repository.ReportProgressPhotoRepository;
import edu.cit.gabutan.report.repository.ReportRepository;
import edu.cit.gabutan.user.entity.User;
import edu.cit.gabutan.user.entity.UserRole;
import edu.cit.gabutan.user.repository.UserRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Service
public class ProgressPhotoService {

    private final ReportProgressPhotoRepository photoRepository;
    private final ReportRepository reportRepository;
    private final UserRepository userRepository;
    private final SupabaseStorageService storageService;
    private final ImageValidationService imageValidationService;

    public ProgressPhotoService(
            ReportProgressPhotoRepository photoRepository,
            ReportRepository reportRepository,
            UserRepository userRepository,
            SupabaseStorageService storageService,
            ImageValidationService imageValidationService) {

        this.photoRepository = photoRepository;
        this.reportRepository = reportRepository;
        this.userRepository = userRepository;
        this.storageService = storageService;
        this.imageValidationService = imageValidationService;
    }

    @Transactional
    public void attachProgressPhoto(
            IssueReport report,
            ReportStatusHistory history,
            User uploader,
            MultipartFile file) {

        if (uploader.getRole() != UserRole.MAINTENANCE_PERSONNEL
                || report.getAssignee() == null
                || !report.getAssignee().getId().equals(uploader.getId())) {

            throw new AccessDeniedException(
                    "Only the assigned maintenance personnel can upload progress photos."
            );
        }

        var validated = imageValidationService.validate(file);

        byte[] fileBytes;

        try {
            fileBytes = file.getBytes();
        } catch (IOException ex) {
            throw new IllegalArgumentException(
                    "Unable to read the uploaded progress photo."
            );
        }

        String extension =
                validated.contentType().equals("image/png")
                        ? ".png"
                        : ".jpg";

        String storagePath = report.getId()
                + "/progress/"
                + UUID.randomUUID()
                + extension;

        storageService.upload(
                storagePath,
                fileBytes,
                validated.contentType()
        );

        try {
            ReportProgressPhoto photo = new ReportProgressPhoto();

            photo.setReport(report);
            photo.setStatusHistory(history);
            photo.setUploadedBy(uploader);
            photo.setStoragePath(storagePath);
            photo.setOriginalFileName(validated.originalFileName());
            photo.setContentType(validated.contentType());
            photo.setFileSize(file.getSize());

            photoRepository.save(photo);

            // Remove the Storage object if the database transaction rolls back.
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(
                        new TransactionSynchronization() {
                            @Override
                            public void afterCompletion(int status) {
                                if (status != STATUS_COMMITTED) {
                                    try {
                                        storageService.delete(storagePath);
                                    } catch (Exception ex) {
                                        // Cleanup failure should be logged in production.
                                    }
                                }
                            }
                        }
                );
            }

        } catch (RuntimeException ex) {
            try {
                storageService.delete(storagePath);
            } catch (Exception cleanupException) {
                ex.addSuppressed(cleanupException);
            }

            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public List<ReportProgressPhotoResponse> getProgressPhotos(
            String email,
            Long reportId) {

        findAccessibleReport(email, reportId);

        return photoRepository
                .findByReport_IdOrderByUploadedAtDesc(reportId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PhotoContent getProgressPhoto(
            String email,
            Long reportId,
            Long photoId) {

        findAccessibleReport(email, reportId);

        ReportProgressPhoto photo = photoRepository
                .findByIdAndReport_Id(photoId, reportId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Progress photo not found."
                        ));

        byte[] bytes = storageService.download(photo.getStoragePath());

        return new PhotoContent(
                bytes,
                photo.getContentType(),
                photo.getOriginalFileName()
        );
    }

    private IssueReport findAccessibleReport(
            String email,
            Long reportId) {

        User requester = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found."));

        IssueReport report = reportRepository.findById(reportId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Report not found."));

        boolean isResidentOwner =
                requester.getRole() == UserRole.RESIDENT
                && report.getResident().getId().equals(requester.getId());

        boolean isBarangayPersonnel =
                requester.getRole() == UserRole.BARANGAY_PERSONNEL;

        boolean isAdmin =
                requester.getRole() == UserRole.ADMIN;

        boolean isAssignedMaintenance =
                requester.getRole() == UserRole.MAINTENANCE_PERSONNEL
                && report.getAssignee() != null
                && report.getAssignee().getId().equals(requester.getId());

        if (!isResidentOwner
                && !isBarangayPersonnel
                && !isAdmin
                && !isAssignedMaintenance) {

            throw new AccessDeniedException(
                    "You are not authorized to view these progress photos."
            );
        }

        return report;
    }

    private ReportProgressPhotoResponse toResponse(
            ReportProgressPhoto photo) {

        return new ReportProgressPhotoResponse(
                photo.getId(),
                photo.getReport().getId(),
                photo.getStatusHistory().getId(),
                photo.getUploadedBy().getFullName(),
                photo.getOriginalFileName(),
                photo.getContentType(),
                photo.getFileSize(),
                photo.getStatusHistory().getNewStatus(),
                photo.getStatusHistory().getRemarks(),
                photo.getUploadedAt()
        );
    }

    public record PhotoContent(
            byte[] bytes,
            String contentType,
            String originalFileName
    ) {}
}