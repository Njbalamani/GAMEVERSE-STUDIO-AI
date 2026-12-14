package com.gameverse.studio.repository;

import com.gameverse.studio.domain.ReleaseRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReleaseRecordRepository extends JpaRepository<ReleaseRecord, Long> {
    List<ReleaseRecord> findByProjectIdOrderByCreatedAtDesc(Long projectId);

    Optional<ReleaseRecord> findByIdAndProjectId(Long id, Long projectId);

    long countByProjectId(Long projectId);
}
