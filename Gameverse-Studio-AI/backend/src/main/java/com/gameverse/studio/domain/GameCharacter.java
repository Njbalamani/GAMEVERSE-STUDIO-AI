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
@Table(name = "game_character", indexes = {
        @Index(name = "idx_character_project", columnList = "project_id")
})
@Getter
@Setter
@NoArgsConstructor
public class GameCharacter extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private GameProject project;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(length = 120)
    private String role;

    @Column(length = 120)
    private String archetype;

    @Column(columnDefinition = "TEXT")
    private String biography;

    @Column(columnDefinition = "TEXT")
    private String appearance;

    @Column(columnDefinition = "TEXT")
    private String personality;

    @Column(columnDefinition = "TEXT")
    private String dialogueStyle;

    @Column(length = 400)
    private String tags;

    private Integer affinity = 50;

    private Long portraitAssetId;

    @Column(length = 20)
    private String accentColor = "#22d3ee";
}
