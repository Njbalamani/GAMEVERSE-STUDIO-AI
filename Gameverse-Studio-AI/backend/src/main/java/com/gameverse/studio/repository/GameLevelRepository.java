package com.gameverse.studio.repository;

import com.gameverse.studio.domain.GameLevel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GameLevelRepository extends JpaRepository<GameLevel, Long> {
    List<GameLevel> findByProjectIdOrderByUpdatedAtDesc(Long projectId);

    Optional<GameLevel> findByIdAndProjectId(Long id, Long projectId);

    Optional<GameLevel> findByProjectIdAndCode(Long projectId, String code);

    long countByProjectId(Long projectId);
}
