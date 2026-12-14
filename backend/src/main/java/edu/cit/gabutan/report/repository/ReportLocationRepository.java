package edu.cit.gabutan.report.repository;

import edu.cit.gabutan.report.entity.ReportLocation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ReportLocationRepository
        extends JpaRepository<ReportLocation, Long> {

    Optional<ReportLocation> findByReportId(Long reportId);
}