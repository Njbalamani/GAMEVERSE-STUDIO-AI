package com.gameverse.studio.repository;

import com.gameverse.studio.domain.GameWorld;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GameWorldRepository extends JpaRepository<GameWorld, Long> {
    List<GameWorld> findByProjectIdOrderByUpdatedAtDesc(Long projectId);

    Optional<GameWorld> findByIdAndProjectId(Long id, Long projectId);

    long countByProjectId(Long projectId);
}
