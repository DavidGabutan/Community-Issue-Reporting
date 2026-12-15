package edu.cit.gabutan.report.service;

import edu.cit.gabutan.common.error.ResourceNotFoundException;
import edu.cit.gabutan.report.entity.IssueReport;
import edu.cit.gabutan.report.entity.ReportPhoto;
import edu.cit.gabutan.report.repository.ReportPhotoRepository;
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
import java.util.UUID;

@Service
public class ReportPhotoService {

    private final ReportPhotoRepository photoRepository;
    private final ReportRepository reportRepository;
    private final UserRepository userRepository;
    private final SupabaseStorageService storageService;
    private final ImageValidationService imageValidationService;

    public ReportPhotoService(
            ReportPhotoRepository photoRepository,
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

    public void attachPhoto(IssueReport report, MultipartFile file) {

        var validated = imageValidationService.validate(file);

        byte[] fileBytes;

        try {
            fileBytes = file.getBytes();
        } catch (IOException ex) {
            throw new IllegalArgumentException(
                    "Unable to read the uploaded photo."
            );
        }

        String extension = validated.contentType().equals("image/png")
                ? ".png"
                : ".jpg";

        String storagePath = report.getId()
                + "/" + UUID.randomUUID() + extension;

        storageService.upload(
                storagePath,
                fileBytes,
                validated.contentType()
        );

        try {
            ReportPhoto photo = new ReportPhoto();

            photo.setReport(report);
            photo.setStoragePath(storagePath);
            photo.setOriginalFileName(
                    validated.originalFileName()
            );
            photo.setContentType(validated.contentType());
            photo.setFileSize(file.getSize());

            photoRepository.save(photo);

            // Remove the uploaded object if the database transaction rolls back.
            if (TransactionSynchronizationManager
                    .isSynchronizationActive()) {

                TransactionSynchronizationManager
                        .registerSynchronization(
                                new TransactionSynchronization() {
                                    @Override
                                    public void afterCompletion(int status) {
                                        if (status != STATUS_COMMITTED) {
                                            try {
                                                storageService.delete(storagePath);
                                            } catch (Exception ex) {
                                                // Log cleanup failure in production.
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
    public PhotoContent getPhoto(String email, Long reportId) {

        User requester = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found."));

        IssueReport report = reportRepository.findById(reportId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Report not found."));

        boolean isResidentOwner =
                requester.getRole() == UserRole.RESIDENT
                && report.getResident().getId()
                        .equals(requester.getId());

        boolean isBarangayPersonnel =
                requester.getRole() == UserRole.BARANGAY_PERSONNEL;

        boolean isAdmin =
                requester.getRole() == UserRole.ADMIN;

        boolean isAssignedMaintenance =
                requester.getRole() == UserRole.MAINTENANCE_PERSONNEL
                && report.getAssignee() != null
                && report.getAssignee().getId()
                        .equals(requester.getId());

        if (!isResidentOwner
                && !isBarangayPersonnel
                && !isAdmin
                && !isAssignedMaintenance) {

            throw new AccessDeniedException(
                    "You are not authorized to view this photo."
            );
        }

        ReportPhoto photo = photoRepository
                .findByReport_Id(reportId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "No photo is attached to this report."
                        ));

        byte[] bytes = storageService.download(
                photo.getStoragePath()
        );

        return new PhotoContent(
                bytes,
                photo.getContentType(),
                photo.getOriginalFileName()
        );
    }

    public record PhotoContent(
            byte[] bytes,
            String contentType,
            String originalFileName
    ) {}
}