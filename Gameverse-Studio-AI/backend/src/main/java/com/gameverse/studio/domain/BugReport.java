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

@Entity
@Table(name = "bug_report", indexes = {
        @Index(name = "idx_bug_project", columnList = "project_id"),
        @Index(name = "idx_bug_status", columnList = "status"),
        @Index(name = "idx_bug_severity", columnList = "severity")
})
@Getter
@Setter
@NoArgsConstructor
public class BugReport extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private GameProject project;

    @Column(nullable = false, length = 240)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Enums.BugSeverity severity = Enums.BugSeverity.MEDIUM;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Enums.BugStatus status = Enums.BugStatus.OPEN;

    @Column(length = 80)
    private String category;

    @Column(length = 120)
    private String reporter;

    @Column(length = 120)
    private String assignee;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "level_id")
    private GameLevel level;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "build_id")
    private BuildRecord build;

    @Column(length = 80)
    private String aiCategory;

    private Double aiConfidence;
}
