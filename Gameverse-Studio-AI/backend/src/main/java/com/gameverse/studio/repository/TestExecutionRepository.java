package com.gameverse.studio.repository;

import com.gameverse.studio.domain.TestExecution;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TestExecutionRepository extends JpaRepository<TestExecution, Long> {
    List<TestExecution> findByTestCaseIdOrderByExecutedAtDesc(Long testCaseId);

    @Query("select e from TestExecution e where e.testCase.project.id = :projectId order by e.executedAt desc")
    List<TestExecution> findByProject(@Param("projectId") Long projectId);

    long countByTestCaseId(Long testCaseId);
}
