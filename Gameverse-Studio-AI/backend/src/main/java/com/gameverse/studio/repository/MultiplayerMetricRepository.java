package com.gameverse.studio.repository;

import com.gameverse.studio.domain.MultiplayerMetric;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MultiplayerMetricRepository extends JpaRepository<MultiplayerMetric, Long> {
    List<MultiplayerMetric> findByProjectIdOrderByCapturedAtAsc(Long projectId);

    List<MultiplayerMetric> findTop60ByProjectIdOrderByCapturedAtDesc(Long projectId);

    Optional<MultiplayerMetric> findTopByProjectIdOrderByCapturedAtDesc(Long projectId);

    long countByProjectId(Long projectId);
}
