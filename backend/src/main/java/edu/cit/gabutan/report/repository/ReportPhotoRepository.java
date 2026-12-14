package edu.cit.gabutan.report.repository;

import edu.cit.gabutan.report.entity.ReportPhoto;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ReportPhotoRepository
        extends JpaRepository<ReportPhoto, Long> {

    Optional<ReportPhoto> findByReport_Id(Long reportId);
}