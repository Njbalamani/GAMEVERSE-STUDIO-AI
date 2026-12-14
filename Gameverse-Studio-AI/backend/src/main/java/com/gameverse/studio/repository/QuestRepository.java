package com.gameverse.studio.repository;

import com.gameverse.studio.domain.Quest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface QuestRepository extends JpaRepository<Quest, Long> {
    List<Quest> findByProjectIdOrderByUpdatedAtDesc(Long projectId);

    Optional<Quest> findByIdAndProjectId(Long id, Long projectId);

    long countByProjectId(Long projectId);
}
