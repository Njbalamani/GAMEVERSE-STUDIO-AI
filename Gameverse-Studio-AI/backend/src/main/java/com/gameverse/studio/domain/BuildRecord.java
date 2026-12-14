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
@Table(name = "build_record", indexes = {
        @Index(name = "idx_build_project", columnList = "project_id"),
        @Index(name = "idx_build_channel", columnList = "channel"),
        @Index(name = "idx_build_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
public class BuildRecord extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private GameProject project;

    @Column(nullable = false, length = 80)
    private String version;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Enums.BuildChannel channel = Enums.BuildChannel.DEV;

    @Column(length = 80)
    private String platform;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Enums.BuildStatus status = Enums.BuildStatus.QUEUED;

    @Column(length = 600)
    private String artifactUrl;

    @Column(length = 80)
    private String commitHash;

    @Column(length = 80)
    private String buildSystem;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(length = 120)
    private String createdBy;
}
