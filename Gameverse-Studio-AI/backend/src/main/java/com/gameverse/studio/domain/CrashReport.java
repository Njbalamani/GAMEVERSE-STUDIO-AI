package com.gameverse.studio.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "crash_report", indexes = {
        @Index(name = "idx_crash_project", columnList = "project_id"),
        @Index(name = "idx_crash_build", columnList = "build_id")
})
@Getter
@Setter
@NoArgsConstructor
public class CrashReport extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private GameProject project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "build_id")
    private BuildRecord build;

    @Column(length = 80)
    private String platform;

    @Column(columnDefinition = "TEXT")
    private String stackTrace;

    @Column(length = 40)
    private String signal;

    private Instant occurredAt;

    @Column(length = 80)
    private String ingestedFrom;

    @Column(columnDefinition = "TEXT")
    private String aiSummary;

    private Double aiConfidence;
}
