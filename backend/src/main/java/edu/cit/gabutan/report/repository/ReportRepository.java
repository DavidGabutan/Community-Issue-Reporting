package edu.cit.gabutan.report.repository;

import edu.cit.gabutan.report.entity.IssueReport;
import edu.cit.gabutan.report.entity.ReportStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ReportRepository
        extends JpaRepository<IssueReport, Long>,
                JpaSpecificationExecutor<IssueReport> {

    List<IssueReport> findByResidentIdOrderByCreatedAtDesc(Long residentId);

    List<IssueReport> findByStatusOrderByCreatedAtDesc(ReportStatus status);

    List<IssueReport> findAllByOrderByCreatedAtDesc();

    List<IssueReport> findByAssignee_IdOrderByCreatedAtDesc(Long assigneeId);

    @Query("""
        SELECT r.status, COUNT(r)
        FROM IssueReport r
        GROUP BY r.status
        ORDER BY r.status
    """)
    List<Object[]> countReportsByStatus();

    @Query("""
        SELECT r.category.categoryName, COUNT(r)
        FROM IssueReport r
        GROUP BY r.category.categoryName
        ORDER BY r.category.categoryName
    """)
    List<Object[]> countReportsByCategory();
}