package edu.cit.gabutan.report.repository;

import edu.cit.gabutan.report.entity.ReportStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReportStatusHistoryRepository
        extends JpaRepository<ReportStatusHistory, Long> {

    List<ReportStatusHistory> findByReport_IdOrderByChangedAtAsc(
            Long reportId);
}