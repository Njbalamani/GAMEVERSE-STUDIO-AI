package com.gameverse.studio.service;

import com.gameverse.studio.domain.Enums;
import com.gameverse.studio.domain.GameProject;
import com.gameverse.studio.domain.MultiplayerMetric;
import com.gameverse.studio.repository.MultiplayerMetricRepository;
import com.gameverse.studio.security.CurrentUserService;
import com.gameverse.studio.web.ApiException;
import com.gameverse.studio.web.dto.Dtos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

@Service
public class MultiplayerService {

    private final MultiplayerMetricRepository metricRepository;
    private final ProjectService projectService;
    private final ProjectAccessService accessService;
    private final CurrentUserService currentUserService;
    private final AuditService auditService;
    private final ActivityPublisher activityPublisher;

    public MultiplayerService(MultiplayerMetricRepository metricRepository, ProjectService projectService,
                              ProjectAccessService accessService, CurrentUserService currentUserService,
                              AuditService auditService, ActivityPublisher activityPublisher) {
        this.metricRepository = metricRepository;
        this.projectService = projectService;
        this.accessService = accessService;
        this.currentUserService = currentUserService;
        this.auditService = auditService;
        this.activityPublisher = activityPublisher;
    }

    @Transactional
    public Dtos.MetricDto ingest(Long projectId, Dtos.MetricRequest request) {
        GameProject project = projectService.requireProject(projectId);
        accessService.requireContributor(project, currentUserService.require());
        validate(request);
        MultiplayerMetric metric = new MultiplayerMetric();
        metric.setProject(project);
        metric.setCapturedAt(request.capturedAt() == null ? Instant.now() : request.capturedAt());
        metric.setSource(request.source() == null ? Enums.MetricSource.LIVE_IMPORT : request.source());
        metric.setConcurrentPlayers(request.concurrentPlayers());
        metric.setActiveSessions(request.activeSessions());
        metric.setAvgLatencyMs(request.avgLatencyMs());
        metric.setP95LatencyMs(request.p95LatencyMs());
        metric.setServerHealth(request.serverHealth() == null ? Enums.ServerHealth.HEALTHY : request.serverHealth());
        metric.setMatchmakingAvgMs(request.matchmakingAvgMs());
        metric.setErrorRate(request.errorRate());
        metric.setIncidents(request.incidents());
        metric = metricRepository.save(metric);
        auditService.log("TELEMETRY_INGESTED", "MultiplayerMetric", metric.getId(), projectId,
                "source=" + metric.getSource());
        activityPublisher.project(projectId, "TELEMETRY_INGESTED", "MultiplayerMetric", metric.getId());
        return toDto(metric);
    }

    @Transactional(readOnly = true)
    public Dtos.TelemetrySummary summary(Long projectId) {
        GameProject project = projectService.requireProject(projectId);
        accessService.requireRead(project, currentUserService.require());
        List<MultiplayerMetric> descending = metricRepository.findTop60ByProjectIdOrderByCapturedAtDesc(projectId);
        List<MultiplayerMetric> ascending = new ArrayList<>(descending);
        java.util.Collections.reverse(ascending);
        List<Dtos.MetricDto> series = ascending.stream().map(this::toDto).toList();
        boolean synthetic = !series.isEmpty() && ascending.stream()
                .allMatch(m -> m.getSource() == Enums.MetricSource.SYNTHETIC);
        boolean mixed = ascending.stream().anyMatch(m -> m.getSource() == Enums.MetricSource.SYNTHETIC)
                && ascending.stream().anyMatch(m -> m.getSource() == Enums.MetricSource.LIVE_IMPORT);
        int latestConcurrent = ascending.isEmpty() ? 0 : ascending.get(ascending.size() - 1).getConcurrentPlayers();
        int peak = ascending.stream().mapToInt(MultiplayerMetric::getConcurrentPlayers).max().orElse(0);
        double avgLatency = ascending.stream().mapToDouble(MultiplayerMetric::getAvgLatencyMs).average().orElse(0);
        double avgError = ascending.stream().mapToDouble(MultiplayerMetric::getErrorRate).average().orElse(0);
        String latestHealth = ascending.isEmpty() ? "NO_DATA"
                : ascending.get(ascending.size() - 1).getServerHealth().name();
        Map<String, Long> health = new LinkedHashMap<>();
        for (Enums.ServerHealth h : Enums.ServerHealth.values()) {
            health.put(h.name(), ascending.stream().filter(m -> m.getServerHealth() == h).count());
        }
        return new Dtos.TelemetrySummary(synthetic || mixed, series.size(), latestConcurrent, peak,
                Math.round(avgLatency * 100.0) / 100.0, Math.round(avgError * 10000.0) / 100.0,
                latestHealth, series, health);
    }

    @Transactional
    public Dtos.TelemetrySummary simulate(Long projectId, int count) {
        GameProject project = projectService.requireProject(projectId);
        accessService.requireContributor(project, currentUserService.require());
        int points = Math.max(1, Math.min(count, 60));
        Random random = new Random();
        Instant base = Instant.now().minusSeconds(points * 60L);
        for (int i = 0; i < points; i++) {
            MultiplayerMetric metric = new MultiplayerMetric();
            metric.setProject(project);
            metric.setCapturedAt(base.plusSeconds(i * 60L));
            metric.setSource(Enums.MetricSource.SYNTHETIC);
            int concurrent = 120 + random.nextInt(380);
            metric.setConcurrentPlayers(concurrent);
            metric.setActiveSessions(concurrent / 2 + random.nextInt(40));
            double latency = 28 + random.nextDouble() * 45;
            metric.setAvgLatencyMs(Math.round(latency * 100.0) / 100.0);
            metric.setP95LatencyMs(Math.round(latency * 1.8 * 100.0) / 100.0);
            metric.setServerHealth(random.nextInt(12) == 0 ? Enums.ServerHealth.DEGRADED : Enums.ServerHealth.HEALTHY);
            metric.setMatchmakingAvgMs(Math.round((40 + random.nextDouble() * 70) * 100.0) / 100.0);
            metric.setErrorRate(Math.round(random.nextDouble() * 0.022 * 10000.0) / 10000.0);
            metric.setIncidents(random.nextInt(3) == 0 ? 1 : 0);
            metricRepository.save(metric);
        }
        auditService.log("SYNTHETIC_TELEMETRY_GENERATED", "MultiplayerMetric", null, projectId,
                "Generated " + points + " synthetic telemetry points for development. Not live player data.");
        activityPublisher.project(projectId, "SYNTHETIC_TELEMETRY_GENERATED", "MultiplayerMetric", null);
        return summary(projectId);
    }

    private void validate(Dtos.MetricRequest request) {
        if (request.concurrentPlayers() < 0 || request.activeSessions() < 0 || request.incidents() < 0) {
            throw ApiException.badRequest("Players, sessions and incidents cannot be negative");
        }
        if (request.avgLatencyMs() < 0 || request.p95LatencyMs() < 0 || request.matchmakingAvgMs() < 0) {
            throw ApiException.badRequest("Latency values cannot be negative");
        }
        if (request.errorRate() < 0 || request.errorRate() > 1) {
            throw ApiException.badRequest("Error rate must be between 0 and 1 (fraction)");
        }
    }

    public Dtos.MetricDto toDto(MultiplayerMetric m) {
        return new Dtos.MetricDto(m.getId(), m.getProject().getId(), m.getCapturedAt(), m.getSource().name(),
                m.getConcurrentPlayers(), m.getActiveSessions(), m.getAvgLatencyMs(), m.getP95LatencyMs(),
                m.getServerHealth().name(), m.getMatchmakingAvgMs(), m.getErrorRate(), m.getIncidents());
    }
}

