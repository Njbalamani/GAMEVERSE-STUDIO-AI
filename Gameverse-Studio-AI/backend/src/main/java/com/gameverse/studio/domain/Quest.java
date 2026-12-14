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
@Table(name = "quest", indexes = {
        @Index(name = "idx_quest_project", columnList = "project_id"),
        @Index(name = "idx_quest_level", columnList = "level_id")
})
@Getter
@Setter
@NoArgsConstructor
public class Quest extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private GameProject project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "level_id")
    private GameLevel level;

    @Column(nullable = false, length = 240)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(columnDefinition = "TEXT")
    private String objectivesJson;

    @Column(columnDefinition = "TEXT")
    private String rewards;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Enums.QuestStatus status = Enums.QuestStatus.DRAFT;

    private Long narrativeRecordId;
}
