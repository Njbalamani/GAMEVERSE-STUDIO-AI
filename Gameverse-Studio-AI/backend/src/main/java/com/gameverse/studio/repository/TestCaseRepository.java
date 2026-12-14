package com.gameverse.studio.repository;

import com.gameverse.studio.domain.TestCase;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TestCaseRepository extends JpaRepository<TestCase, Long> {
    List<TestCase> findByProjectIdOrderByUpdatedAtDesc(Long projectId);

    Optional<TestCase> findByIdAndProjectId(Long id, Long projectId);

    long countByProjectId(Long projectId);
}
