package com.gameverse.studio.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gameverse.studio.domain.Enums;
import com.gameverse.studio.domain.GameLevel;
import com.gameverse.studio.domain.GameProject;
import com.gameverse.studio.domain.GameWorld;
import com.gameverse.studio.domain.Quest;
import com.gameverse.studio.repository.BugReportRepository;
import com.gameverse.studio.repository.GameLevelRepository;
import com.gameverse.studio.repository.GameWorldRepository;
import com.gameverse.studio.repository.QuestRepository;
import com.gameverse.studio.security.CurrentUserService;
import com.gameverse.studio.web.ApiException;
import com.gameverse.studio.web.dto.Dtos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class LevelService {

    private final GameLevelRepository levelRepository;
    private final GameWorldRepository worldRepository;
    private final QuestRepository questRepository;
    private final BugReportRepository bugRepository;
    private final ProjectService projectService;
    private final ProjectAccessService accessService;
    private final CurrentUserService currentUserService;
    private final AuditService auditService;
    private final ActivityPublisher activityPublisher;
    private final ObjectMapper objectMapper;

    public LevelService(GameLevelRepository levelRepository, GameWorldRepository worldRepository,
                        QuestRepository questRepository, BugReportRepository bugRepository,
                        ProjectService projectService, ProjectAccessService accessService,
                        CurrentUserService currentUserService, AuditService auditService,
                        ActivityPublisher activityPublisher, ObjectMapper objectMapper) {
        this.levelRepository = levelRepository;
        this.worldRepository = worldRepository;
        this.questRepository = questRepository;
        this.bugRepository = bugRepository;
        this.projectService = projectService;
        this.accessService = accessService;
        this.currentUserService = currentUserService;
        this.auditService = auditService;
        this.activityPublisher = activityPublisher;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<Dtos.LevelDto> list(Long projectId) {
        GameProject project = projectService.requireProject(projectId);
        accessService.requireRead(project, currentUserService.require());
        return levelRepository.findByProjectIdOrderByUpdatedAtDesc(projectId).stream()
                .map(this::toDto).toList();
    }

    @Transactional
    public Dtos.LevelDto create(Long projectId, Dtos.LevelRequest request) {
        GameProject project = projectService.requireProject(projectId);
        accessService.requireContributor(project, currentUserService.require());
        String code = normalizeCode(request.code());
        if (levelRepository.findByProjectIdAndCode(projectId, code).isPresent()) {
            throw ApiException.conflict("A level with code " + code + " already exists in this project");
        }
        GameLevel level = new GameLevel();
        level.setProject(project);
        level.setCode(code);
        apply(level, projectId, request);
        level.setVersion(1);
        level.setApprovalStatus(Enums.ApprovalStatus.DRAFT);
        level = levelRepository.save(level);
        auditService.log("LEVEL_CREATED", "GameLevel", level.getId(), projectId, level.getCode());
        activityPublisher.project(projectId, "LEVEL_CREATED", "GameLevel", level.getId());
        return toDto(level);
    }

    @Transactional
    public Dtos.LevelDto update(Long projectId, Long levelId, Dtos.LevelRequest request) {
        GameProject project = projectService.requireProject(projectId);
        accessService.requireContributor(project, currentUserService.require());
        GameLevel level = requireLevel(projectId, levelId);
        String code = normalizeCode(request.code());
        if (!code.equals(level.getCode()) && levelRepository.findByProjectIdAndCode(projectId, code).isPresent()) {
            throw ApiException.conflict("A level with code " + code + " already exists in this project");
        }
        level.setCode(code);
        apply(level, projectId, request);
        level.setVersion(level.getVersion() + 1);
        level.setApprovalStatus(Enums.ApprovalStatus.DRAFT);
        level = levelRepository.save(level);
        auditService.log("LEVEL_UPDATED", "GameLevel", level.getId(), projectId, "Version " + level.getVersion());
        activityPublisher.project(projectId, "LEVEL_UPDATED", "GameLevel", level.getId());
        return toDto(level);
    }

    @Transactional
    public Dtos.LevelDto review(Long projectId, Long levelId, Dtos.ApprovalRequest request) {
        GameProject project = projectService.requireProject(projectId);
        accessService.requireManager(project, currentUserService.require());
        GameLevel level = requireLevel(projectId, levelId);
        level.setApprovalStatus(request.status());
        if (request.playtestSummary() != null) {
            level.setPlaytestSummary(request.playtestSummary());
        }
        level = levelRepository.save(level);
        auditService.log("LEVEL_REVIEWED", "GameLevel", level.getId(), projectId,
                request.status() + (request.notes() == null ? "" : ": " + request.notes()));
        activityPublisher.project(projectId, "LEVEL_REVIEWED", "GameLevel", level.getId());
        return toDto(level);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> explorer(Long projectId, Long levelId) {
        GameProject project = projectService.requireProject(projectId);
        accessService.requireRead(project, currentUserService.require());
        GameLevel level = requireLevel(projectId, levelId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("level", toDto(level));
        result.put("objectives", parseArray(level.getObjectivesJson()));
        result.put("spawnPoints", parseArray(level.getSpawnPointsJson()));
        result.put("checkpoints", parseArray(level.getCheckpointsJson()));
        result.put("dependencies", level.getDependencies() == null ? List.of()
                : Arrays.stream(level.getDependencies().split(","))
                .map(String::trim).filter(s -> !s.isBlank()).toList());
        List<Quest> quests = questRepository.findByProjectIdOrderByUpdatedAtDesc(projectId).stream()
                .filter(q -> q.getLevel() != null && q.getLevel().getId().equals(levelId)).toList();
        result.put("quests", quests.stream().map(q -> Map.of(
                "id", q.getId(), "title", q.getTitle(), "status", q.getStatus().name())).toList());
        result.put("openBugs", bugRepository.findByProjectIdOrderByCreatedAtDesc(projectId).stream()
                .filter(b -> b.getLevel() != null && b.getLevel().getId().equals(levelId)
                        && b.getStatus() == Enums.BugStatus.OPEN).count());
        result.put("world", level.getWorld() == null ? null : Map.of(
                "id", level.getWorld().getId(), "name", level.getWorld().getName(),
                "biome", String.valueOf(level.getWorld().getBiome())));
        return result;
    }

    @Transactional
    public void delete(Long projectId, Long levelId) {
        GameProject project = projectService.requireProject(projectId);
        accessService.requireManager(project, currentUserService.require());
        GameLevel level = requireLevel(projectId, levelId);
        if (levelRepository.findById(levelId).isEmpty()) {
            return;
        }
        long quests = questRepository.findByProjectIdOrderByUpdatedAtDesc(projectId).stream()
                .filter(q -> q.getLevel() != null && q.getLevel().getId().equals(levelId)).count();
        if (quests > 0) {
            throw ApiException.badRequest("Level has linked quests. Reassign or archive them first.");
        }
        levelRepository.delete(level);
        auditService.log("LEVEL_DELETED", "GameLevel", levelId, projectId, level.getCode());
        activityPublisher.project(projectId, "LEVEL_DELETED", "GameLevel", levelId);
    }

    public GameLevel requireLevel(Long projectId, Long levelId) {
        return levelRepository.findByIdAndProjectId(levelId, projectId)
                .orElseThrow(() -> ApiException.notFound("Level not found"));
    }

    private void apply(GameLevel level, Long projectId, Dtos.LevelRequest request) {
        level.setName(request.name().trim());
        level.setEnvironment(request.environment());
        level.setDifficulty(request.difficulty() == null ? Enums.LevelDifficulty.NORMAL : request.difficulty());
        level.setObjectivesJson(request.objectivesJson());
        level.setSpawnPointsJson(request.spawnPointsJson());
        level.setCheckpointsJson(request.checkpointsJson());
        level.setDependencies(request.dependencies());
        level.setPlaytestSummary(request.playtestSummary());
        if (request.worldId() != null) {
            GameWorld world = worldRepository.findByIdAndProjectId(request.worldId(), projectId)
                    .orElseThrow(() -> ApiException.badRequest("World does not belong to this project"));
            level.setWorld(world);
        } else {
            level.setWorld(null);
        }
    }

    private String normalizeCode(String code) {
        String normalized = code.trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9_-]", "-");
        if (normalized.isBlank()) {
            throw ApiException.badRequest("Level code is required");
        }
        return normalized;
    }

    private List<Object> parseArray(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<Object>>() {
            });
        } catch (Exception e) {
            List<Object> fallback = new ArrayList<>();
            fallback.add(Map.of("raw", json, "parseError", "Stored value is not a JSON array"));
            return fallback;
        }
    }

    public Dtos.LevelDto toDto(GameLevel l) {
        return new Dtos.LevelDto(l.getId(), l.getProject().getId(),
                l.getWorld() == null ? null : l.getWorld().getId(),
                l.getWorld() == null ? null : l.getWorld().getName(),
                l.getName(), l.getCode(), l.getEnvironment(), l.getDifficulty().name(),
                l.getObjectivesJson(), l.getSpawnPointsJson(), l.getCheckpointsJson(), l.getDependencies(),
                l.getPlaytestSummary(), l.getApprovalStatus().name(), l.getVersion(),
                l.getCreatedAt(), l.getUpdatedAt());
    }
}
