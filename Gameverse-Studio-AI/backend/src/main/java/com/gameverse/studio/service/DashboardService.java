package com.gameverse.studio.service;

import com.gameverse.studio.domain.AuditLog;
import com.gameverse.studio.domain.BugReport;
import com.gameverse.studio.domain.Enums;
import com.gameverse.studio.domain.GameProject;
import com.gameverse.studio.domain.ReleaseRecord;
import com.gameverse.studio.domain.SceneAsset;
import com.gameverse.studio.domain.User;
import com.gameverse.studio.repository.AIAnalysisRepository;
import com.gameverse.studio.repository.AuditLogRepository;
import com.gameverse.studio.repository.BugReportRepository;
import com.gameverse.studio.repository.BuildRecordRepository;
import com.gameverse.studio.repository.GameProjectRepository;
import com.gameverse.studio.repository.ReleaseRecordRepository;
import com.gameverse.studio.repository.SceneAssetRepository;
import com.gameverse.studio.security.CurrentUserService;
import com.gameverse.studio.web.dto.Dtos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    private final GameProjectRepository projectRepository;
    private final BugReportRepository bugRepository;
    private final SceneAssetRepository assetRepository;
    private final BuildRecordRepository buildRepository;
    private final ReleaseRecordRepository releaseRepository;
    private final AIAnalysisRepository analysisRepository;
    private final AuditLogRepository auditRepository;
    private final CurrentUserService currentUserService;
    private final ProjectAccessService accessService;
    private final ProjectService projectService;
    private final TestingService testingService;
    private final MultiplayerService multiplayerService;

    public DashboardService(GameProjectRepository projectRepository, BugReportRepository bugRepository,
                            SceneAssetRepository assetRepository, BuildRecordRepository buildRepository,
                            ReleaseRecordRepository releaseRepository, AIAnalysisRepository analysisRepository,
                            AuditLogRepository auditRepository, CurrentUserService currentUserService,
                            ProjectAccessService accessService, ProjectService projectService,
                            TestingService testingService, MultiplayerService multiplayerService) {
        this.projectRepository = projectRepository;
        this.bugRepository = bugRepository;
        this.assetRepository = assetRepository;
        this.buildRepository = buildRepository;
        this.releaseRepository = releaseRepository;
        this.analysisRepository = analysisRepository;
        this.auditRepository = auditRepository;
        this.currentUserService = currentUserService;
        this.accessService = accessService;
        this.projectService = projectService;
        this.testingService = testingService;
        this.multiplayerService = multiplayerService;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> overview() {
        User user = currentUserService.require();
        List<GameProject> projects = accessService.isAdmin(user)
                ? projectRepository.findAllByOrderByUpdatedAtDesc()
                : projectRepository.findVisibleToUser(user.getId());
        List<Long> projectIds = projects.stream().map(GameProject::getId).toList();
        Set<Long> idSet = Set.copyOf(projectIds);

        List<BugReport> bugs = new ArrayList<>();
        List<SceneAsset> assets = new ArrayList<>();
        List<ReleaseRecord> releases = new ArrayList<>();
        for (Long id : projectIds) {
            bugs.addAll(bugRepository.findByProjectIdOrderByCreatedAtDesc(id));
            assets.addAll(assetRepository.findByProjectIdOrderByUpdatedAtDesc(id));
            releases.addAll(releaseRepository.findByProjectIdOrderByCreatedAtDesc(id));
        }

        Map<String, Long> bugSeverity = new LinkedHashMap<>();
        for (Enums.BugSeverity severity : Enums.BugSeverity.values()) {
            bugSeverity.put(severity.name(), bugs.stream()
                    .filter(b -> b.getSeverity() == severity).count());
        }
        Map<String, Long> assetsByType = new LinkedHashMap<>();
        for (Enums.AssetType type : Enums.AssetType.values()) {
            assetsByType.put(type.name(), assets.stream().filter(a -> a.getType() == type).count());
        }
        Map<String, Long> releaseStatus = new LinkedHashMap<>();
        for (Enums.ReleaseStatus status : Enums.ReleaseStatus.values()) {
            releaseStatus.put(status.name(), releases.stream().filter(r -> r.getStatus() == status).count());
        }

        Map<String, Long> metrics = new LinkedHashMap<>();
        metrics.put("projects", (long) projects.size());
        metrics.put("assets", (long) assets.size());
        metrics.put("openBugs", bugs.stream().filter(b -> b.getStatus() == Enums.BugStatus.OPEN).count());
        metrics.put("criticalOpenBugs", bugs.stream().filter(b -> b.getStatus() == Enums.BugStatus.OPEN
                && (b.getSeverity() == Enums.BugSeverity.CRITICAL || b.getSeverity() == Enums.BugSeverity.BLOCKER)).count());
        metrics.put("builds", projects.stream().mapToLong(p -> buildRepository.countByProjectId(p.getId())).sum());
        metrics.put("releases", (long) releases.size());
        metrics.put("publishedReleases", releases.stream()
                .filter(r -> r.getStatus() == Enums.ReleaseStatus.PUBLISHED).count());
        metrics.put("aiAnalyses", (long) analysisRepository.findTop50ByOrderByCreatedAtDesc().size());
        metrics.put("members", projects.stream()
                .mapToLong(p -> projectService.toDto(p).memberCount()).sum());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("generatedAt", Instant.now().toString());
        result.put("metrics", metrics);
        result.put("projects", projects.stream().map(projectService::toDto).toList());
        result.put("bugSeverity", bugSeverity);
        result.put("assetsByType", assetsByType);
        result.put("releaseStatus", releaseStatus);
        result.put("activity", auditRepository.findTop100ByOrderByCreatedAtDesc().stream()
                .filter(log -> log.getProjectId() != null && idSet.contains(log.getProjectId()))
                .limit(15).map(this::toAudit).toList());
        result.put("aiAnalyses", analysisRepository.findTop50ByOrderByCreatedAtDesc().stream()
                .filter(a -> a.getProject() != null && idSet.contains(a.getProject().getId()))
                .limit(8).map(a -> new Dtos.AnalysisDto(a.getId(), a.getProject().getId(),
                        a.getAnalysisType().name(), a.getModelName(), a.getModelVersion(), a.getConfidence(),
                        a.getOutputJson(), a.getCreatedBy(), a.getCreatedAt())).toList());
        return result;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> projectDashboard(Long projectId) {
        GameProject project = projectService.requireProject(projectId);
        User user = currentUserService.require();
        accessService.requireRead(project, user);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("generatedAt", Instant.now().toString());
        result.put("project", projectService.toDto(project));
        result.put("counts", projectService.counts(projectId));
        result.put("readiness", testingService.readiness(projectId));
        result.put("telemetry", multiplayerService.summary(projectId));
        result.put("builds", buildRepository.findByProjectIdOrderByCreatedAtDesc(projectId).stream()
                .limit(6).map(b -> Map.of("id", b.getId(), "version", b.getVersion(),
                        "status", b.getStatus().name(), "channel", b.getChannel().name(),
                        "createdAt", b.getCreatedAt().toString())).toList());
        result.put("releases", releaseRepository.findByProjectIdOrderByCreatedAtDesc(projectId).stream()
                .limit(6).map(r -> Map.of("id", r.getId(), "version", r.getVersion(),
                        "status", r.getStatus().name(), "channel", r.getChannel().name(),
                        "createdAt", r.getCreatedAt().toString())).toList());
        result.put("activity", auditRepository.findByProjectIdOrderByCreatedAtDesc(projectId,
                        org.springframework.data.domain.PageRequest.of(0, 15)).stream()
                .map(this::toAudit).toList());
        result.put("bugs", bugRepository.findByProjectIdOrderByCreatedAtDesc(projectId).stream()
                .limit(8).map(b -> Map.of("id", b.getId(), "title", b.getTitle(),
                        "severity", b.getSeverity().name(), "status", b.getStatus().name())).toList());
        result.put("assets", assetRepository.findByProjectIdOrderByUpdatedAtDesc(projectId).stream()
                .limit(8).map(a -> Map.of("id", a.getId(), "name", a.getName(), "type", a.getType().name(),
                        "status", a.getStatus().name())).toList());
        return result;
    }

    @Transactional(readOnly = true)
    public List<Dtos.AuditDto> audit(Long projectId) {
        List<AuditLog> logs;
        if (projectId == null) {
            logs = auditRepository.findAllByOrderByCreatedAtDesc(
                    org.springframework.data.domain.PageRequest.of(0, 100));
        } else {
            GameProject project = projectService.requireProject(projectId);
            accessService.requireRead(project, currentUserService.require());
            logs = auditRepository.findByProjectIdOrderByCreatedAtDesc(projectId,
                    org.springframework.data.domain.PageRequest.of(0, 100));
        }
        return logs.stream().map(this::toAudit).toList();
    }

    private Dtos.AuditDto toAudit(AuditLog log) {
        return new Dtos.AuditDto(log.getId(), log.getActor(), log.getAction(), log.getEntityType(),
                log.getEntityId(), log.getDetail(), log.getProjectId(), log.getIp(), log.getCreatedAt());
    }
}

