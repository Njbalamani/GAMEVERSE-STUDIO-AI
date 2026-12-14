package com.gameverse.studio.repository;

import com.gameverse.studio.domain.BuildRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BuildRecordRepository extends JpaRepository<BuildRecord, Long> {
    List<BuildRecord> findByProjectIdOrderByCreatedAtDesc(Long projectId);

    Optional<BuildRecord> findByIdAndProjectId(Long id, Long projectId);

    long countByProjectId(Long projectId);
}
