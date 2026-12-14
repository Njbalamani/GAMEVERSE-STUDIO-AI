package com.gameverse.studio.repository;

import com.gameverse.studio.domain.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findTop100ByOrderByCreatedAtDesc();

    List<AuditLog> findByProjectIdOrderByCreatedAtDesc(Long projectId, org.springframework.data.domain.Pageable pageable);

    List<AuditLog> findAllByOrderByCreatedAtDesc(org.springframework.data.domain.Pageable pageable);
}
