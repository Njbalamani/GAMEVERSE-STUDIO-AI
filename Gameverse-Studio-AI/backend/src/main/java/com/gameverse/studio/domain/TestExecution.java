package com.gameverse.studio.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "test_execution", indexes = {
        @Index(name = "idx_execution_test_case", columnList = "test_case_id"),
        @Index(name = "idx_execution_build", columnList = "build_id")
})
@Getter
@Setter
@NoArgsConstructor
public class TestExecution extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "test_case_id", nullable = false)
    private TestCase testCase;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "build_id")
    private BuildRecord build;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Enums.ExecutionStatus status = Enums.ExecutionStatus.SKIPPED;

    @Column(length = 120)
    private String executedBy;

    @Column(nullable = false)
    private Instant executedAt = Instant.now();

    private Long durationMs;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(length = 120)
    private String environment;
}
