package com.gameverse.studio.repository;

import com.gameverse.studio.domain.BugReport;
import com.gameverse.studio.domain.Enums;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BugReportRepository extends JpaRepository<BugReport, Long> {
    List<BugReport> findByProjectIdOrderByCreatedAtDesc(Long projectId);

    Optional<BugReport> findByIdAndProjectId(Long id, Long projectId);

    long countByProjectId(Long projectId);

    long countByProjectIdAndStatus(Long projectId, Enums.BugStatus status);

    long countByProjectIdAndSeverityIn(Long projectId, List<Enums.BugSeverity> severities);

    long countByProjectIdAndStatusAndSeverityIn(Long projectId, Enums.BugStatus status,
                                                List<Enums.BugSeverity> severities);
}
