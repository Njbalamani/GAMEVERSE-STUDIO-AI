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

import java.time.Instant;

@Entity
@Table(name = "multiplayer_metric", indexes = {
        @Index(name = "idx_metric_project", columnList = "project_id"),
        @Index(name = "idx_metric_captured", columnList = "captured_at")
})
@Getter
@Setter
@NoArgsConstructor
public class MultiplayerMetric extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private GameProject project;

    @Column(nullable = false)
    private Instant capturedAt = Instant.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Enums.MetricSource source = Enums.MetricSource.SYNTHETIC;

    private int concurrentPlayers;

    private int activeSessions;

    private double avgLatencyMs;

    private double p95LatencyMs;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Enums.ServerHealth serverHealth = Enums.ServerHealth.HEALTHY;

    private double matchmakingAvgMs;

    private double errorRate;

    private int incidents;
}
