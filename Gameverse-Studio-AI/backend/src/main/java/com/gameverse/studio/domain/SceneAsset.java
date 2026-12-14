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
@Table(name = "scene_asset", indexes = {
        @Index(name = "idx_asset_project", columnList = "project_id"),
        @Index(name = "idx_asset_type", columnList = "type"),
        @Index(name = "idx_asset_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
public class SceneAsset extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private GameProject project;

    @Column(nullable = false, length = 200)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Enums.AssetType type = Enums.AssetType.OTHER;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(length = 500)
    private String tags;

    @Column(length = 600)
    private String storagePath;

    @Column(length = 120)
    private String mimeType;

    private Long fileSize;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Enums.AssetStatus status = Enums.AssetStatus.DRAFT;

    @Column(nullable = false)
    private int currentVersion = 1;

    @Column(columnDefinition = "TEXT")
    private String approvalNotes;

    @Column(length = 120)
    private String approvedBy;
}
