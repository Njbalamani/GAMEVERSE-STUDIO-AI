package com.gameverse.studio.repository;

import com.gameverse.studio.domain.CrashReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CrashReportRepository extends JpaRepository<CrashReport, Long> {
    List<CrashReport> findByProjectIdOrderByOccurredAtDesc(Long projectId);

    Optional<CrashReport> findByIdAndProjectId(Long id, Long projectId);

    long countByProjectId(Long projectId);
}
