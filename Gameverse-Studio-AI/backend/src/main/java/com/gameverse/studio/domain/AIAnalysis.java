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
@Table(name = "ai_analysis", indexes = {
        @Index(name = "idx_ai_project", columnList = "project_id"),
        @Index(name = "idx_ai_type", columnList = "analysis_type")
})
@Getter
@Setter
@NoArgsConstructor
public class AIAnalysis extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id")
    private GameProject project;

    @Enumerated(EnumType.STRING)
    @Column(name = "analysis_type", nullable = false, length = 40)
    private Enums.AnalysisType analysisType;

    @Column(columnDefinition = "TEXT")
    private String inputRef;

    @Column(length = 120)
    private String modelName;

    @Column(length = 60)
    private String modelVersion;

    @Column(columnDefinition = "TEXT")
    private String outputJson;

    private Double confidence;

    @Column(length = 120)
    private String createdBy;
}
