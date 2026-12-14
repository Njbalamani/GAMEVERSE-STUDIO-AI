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
@Table(name = "narrative_record", indexes = {
        @Index(name = "idx_narrative_project", columnList = "project_id"),
        @Index(name = "idx_narrative_kind", columnList = "kind")
})
@Getter
@Setter
@NoArgsConstructor
public class NarrativeRecord extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private GameProject project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "character_id")
    private GameCharacter character;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private Enums.NarrativeKind kind = Enums.NarrativeKind.STORYLINE;

    @Column(nullable = false, length = 240)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Enums.NarrativeStatus status = Enums.NarrativeStatus.DRAFT;

    private Long aiAnalysisId;

    @Column(columnDefinition = "TEXT")
    private String reviewerNotes;

    @Column(length = 120)
    private String createdBy;
}
