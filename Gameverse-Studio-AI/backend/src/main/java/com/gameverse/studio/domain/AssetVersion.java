package com.gameverse.studio.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "asset_version",
        uniqueConstraints = @UniqueConstraint(name = "uk_asset_version", columnNames = {"asset_id", "version_number"}),
        indexes = @Index(name = "idx_asset_version_asset", columnList = "asset_id"))
@Getter
@Setter
@NoArgsConstructor
public class AssetVersion extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asset_id", nullable = false)
    private SceneAsset asset;

    @Column(name = "version_number", nullable = false)
    private int versionNumber;

    @Column(length = 600)
    private String storagePath;

    @Column(length = 120)
    private String mimeType;

    private Long fileSize;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(length = 128)
    private String checksum;

    @Column(length = 120)
    private String createdBy;
}
