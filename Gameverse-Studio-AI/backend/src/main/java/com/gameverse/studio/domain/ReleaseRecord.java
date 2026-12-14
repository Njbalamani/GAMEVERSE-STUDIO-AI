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
@Table(name = "release_record", indexes = {
        @Index(name = "idx_release_project", columnList = "project_id"),
        @Index(name = "idx_release_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
public class ReleaseRecord extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private GameProject project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "build_id")
    private BuildRecord build;

    @Column(nullable = false, length = 80)
    private String version;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Enums.BuildChannel channel = Enums.BuildChannel.STAGING;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Enums.ReleaseStatus status = Enums.ReleaseStatus.DRAFT;

    @Column(columnDefinition = "TEXT")
    private String releaseNotes;

    @Column(columnDefinition = "TEXT")
    private String rollbackNotes;

    @Column(length = 120)
    private String approvedBy;

    private Instant deployedAt;
}
