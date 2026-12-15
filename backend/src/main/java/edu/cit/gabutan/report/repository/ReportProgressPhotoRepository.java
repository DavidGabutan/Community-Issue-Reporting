package edu.cit.gabutan.report.repository;

import edu.cit.gabutan.report.entity.ReportProgressPhoto;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReportProgressPhotoRepository
        extends JpaRepository<ReportProgressPhoto, Long> {

    List<ReportProgressPhoto> findByReport_IdOrderByUploadedAtDesc(
            Long reportId
    );

    Optional<ReportProgressPhoto> findByIdAndReport_Id(
            Long photoId,
            Long reportId
    );
}