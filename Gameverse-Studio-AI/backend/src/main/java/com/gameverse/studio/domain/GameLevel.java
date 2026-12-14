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
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "game_level",
        uniqueConstraints = @UniqueConstraint(name = "uk_level_project_code", columnNames = {"project_id", "code"}),
        indexes = {
                @Index(name = "idx_level_project", columnList = "project_id"),
                @Index(name = "idx_level_world", columnList = "world_id")
        })
@Getter
@Setter
@NoArgsConstructor
public class GameLevel extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private GameProject project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "world_id")
    private GameWorld world;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(nullable = false, length = 60)
    private String code;

    @Column(columnDefinition = "TEXT")
    private String environment;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Enums.LevelDifficulty difficulty = Enums.LevelDifficulty.NORMAL;

    @Column(columnDefinition = "TEXT")
    private String objectivesJson;

    @Column(columnDefinition = "TEXT")
    private String spawnPointsJson;

    @Column(columnDefinition = "TEXT")
    private String checkpointsJson;

    @Column(columnDefinition = "TEXT")
    private String dependencies;

    @Column(columnDefinition = "TEXT")
    private String playtestSummary;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Enums.ApprovalStatus approvalStatus = Enums.ApprovalStatus.DRAFT;

    @Column(nullable = false)
    private int version = 1;
}
