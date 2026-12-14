package com.gameverse.studio.repository;

import com.gameverse.studio.domain.AIAnalysis;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AIAnalysisRepository extends JpaRepository<AIAnalysis, Long> {
    List<AIAnalysis> findByProjectIdOrderByCreatedAtDesc(Long projectId);

    List<AIAnalysis> findTop50ByOrderByCreatedAtDesc();
}
