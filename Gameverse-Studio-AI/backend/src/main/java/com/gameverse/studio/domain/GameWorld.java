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

@Entity
@Table(name = "game_world", indexes = {
        @Index(name = "idx_world_project", columnList = "project_id")
})
@Getter
@Setter
@NoArgsConstructor
public class GameWorld extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private GameProject project;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(length = 120)
    private String biome;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(columnDefinition = "TEXT")
    private String lore;

    private Double gravity = 9.81;

    private Boolean daylightCycle = true;

    @Column(columnDefinition = "TEXT")
    private String sceneJson;

    @Column(length = 20)
    private String thumbnailColor = "#0ea5e9";

    private Integer currentSceneVersion = 0;
}
