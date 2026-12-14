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
@Table(name = "scene_version",
        uniqueConstraints = @UniqueConstraint(name = "uk_scene_version", columnNames = {"world_id", "version_number"}),
        indexes = @Index(name = "idx_scene_version_world", columnList = "world_id"))
@Getter
@Setter
@NoArgsConstructor
public class SceneVersion extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "world_id", nullable = false)
    private GameWorld world;

    @Column(name = "version_number", nullable = false)
    private int versionNumber;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String sceneJson;

    @Column(length = 240)
    private String label;

    @Column(length = 120)
    private String createdBy;
}
