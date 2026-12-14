package com.gameverse.studio.repository;

import com.gameverse.studio.domain.GameCharacter;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GameCharacterRepository extends JpaRepository<GameCharacter, Long> {
    List<GameCharacter> findByProjectIdOrderByNameAsc(Long projectId);

    Optional<GameCharacter> findByIdAndProjectId(Long id, Long projectId);

    long countByProjectId(Long projectId);
}
