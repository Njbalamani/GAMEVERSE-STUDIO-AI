package com.gameverse.studio.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gameverse.studio.domain.GameProject;
import com.gameverse.studio.domain.GameWorld;
import com.gameverse.studio.domain.SceneVersion;
import com.gameverse.studio.domain.User;
import com.gameverse.studio.repository.GameWorldRepository;
import com.gameverse.studio.repository.SceneVersionRepository;
import com.gameverse.studio.security.CurrentUserService;
import com.gameverse.studio.support.SceneTemplates;
import com.gameverse.studio.web.ApiException;
import com.gameverse.studio.web.dto.Dtos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class SceneService {

    private final SceneVersionRepository versionRepository;
    private final GameWorldRepository worldRepository;
    private final ProjectService projectService;
    private final DesignService designService;
    private final ProjectAccessService accessService;
    private final CurrentUserService currentUserService;
    private final AuditService auditService;
    private final ActivityPublisher activityPublisher;
    private final SceneTemplates sceneTemplates;
    private final ObjectMapper objectMapper;

    public SceneService(SceneVersionRepository versionRepository, GameWorldRepository worldRepository,
                        ProjectService projectService, DesignService designService,
                        ProjectAccessService accessService, CurrentUserService currentUserService,
                        AuditService auditService, ActivityPublisher activityPublisher,
                        SceneTemplates sceneTemplates, ObjectMapper objectMapper) {
        this.versionRepository = versionRepository;
        this.worldRepository = worldRepository;
        this.projectService = projectService;
        this.designService = designService;
        this.accessService = accessService;
        this.currentUserService = currentUserService;
        this.auditService = auditService;
        this.activityPublisher = activityPublisher;
        this.sceneTemplates = sceneTemplates;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Dtos.SceneSnapshotDto getScene(Long projectId, Long worldId) {
        GameProject project = projectService.requireProject(projectId);
        User user = currentUserService.require();
        accessService.requireRead(project, user);
        GameWorld world = designService.requireWorld(projectId, worldId);
        if (world.getSceneJson() == null || world.getSceneJson().isBlank()) {
            world.setSceneJson(sceneTemplates.defaultScene(world.getName(), world.getBiome(),
                    world.getThumbnailColor()));
            world.setCurrentSceneVersion(1);
            worldRepository.save(world);
            SceneVersion version = new SceneVersion();
            version.setWorld(world);
            version.setVersionNumber(1);
            version.setSceneJson(world.getSceneJson());
            version.setLabel("Initial template");
            version.setCreatedBy("system");
            versionRepository.save(version);
        }
        return new Dtos.SceneSnapshotDto(world.getId(), world.getCurrentSceneVersion(), world.getSceneJson(),
                "current", world.getUpdatedAt());
    }

    @Transactional
    public Dtos.SceneSnapshotDto saveScene(Long projectId, Long worldId, Dtos.SceneSaveRequest request) {
        GameProject project = projectService.requireProject(projectId);
        User user = currentUserService.require();
        accessService.requireContributor(project, user);
        GameWorld world = designService.requireWorld(projectId, worldId);
        validate(request.sceneJson());
        int next = versionRepository.maxVersion(worldId) + 1;
        SceneVersion version = new SceneVersion();
        version.setWorld(world);
        version.setVersionNumber(next);
        version.setSceneJson(request.sceneJson());
        version.setLabel(request.label() == null || request.label().isBlank()
                ? "Scene save v" + next : request.label());
        version.setCreatedBy(user.getUsername());
        versionRepository.save(version);

        world.setSceneJson(request.sceneJson());
        world.setCurrentSceneVersion(next);
        worldRepository.save(world);

        auditService.log("SCENE_SAVED", "GameWorld", worldId, projectId, "Scene version " + next);
        activityPublisher.project(projectId, "SCENE_SAVED", "SceneVersion", version.getId());
        return new Dtos.SceneSnapshotDto(worldId, next, request.sceneJson(), version.getLabel(), Instant.now());
    }

    @Transactional(readOnly = true)
    public List<Dtos.SceneVersionDto> versions(Long projectId, Long worldId) {
        GameProject project = projectService.requireProject(projectId);
        accessService.requireRead(project, currentUserService.require());
        designService.requireWorld(projectId, worldId);
        return versionRepository.findByWorldIdOrderByVersionNumberDesc(worldId).stream()
                .map(v -> new Dtos.SceneVersionDto(v.getId(), v.getVersionNumber(), v.getLabel(),
                        v.getCreatedBy(), v.getCreatedAt()))
                .toList();
    }

    @Transactional
    public Dtos.SceneSnapshotDto restore(Long projectId, Long worldId, int versionNumber) {
        GameProject project = projectService.requireProject(projectId);
        User user = currentUserService.require();
        accessService.requireContributor(project, user);
        GameWorld world = designService.requireWorld(projectId, worldId);
        SceneVersion source = versionRepository.findByWorldIdAndVersionNumber(worldId, versionNumber)
                .orElseThrow(() -> ApiException.notFound("Scene version not found"));
        int next = versionRepository.maxVersion(worldId) + 1;
        SceneVersion restored = new SceneVersion();
        restored.setWorld(world);
        restored.setVersionNumber(next);
        restored.setSceneJson(source.getSceneJson());
        restored.setLabel("Restored from v" + versionNumber);
        restored.setCreatedBy(user.getUsername());
        versionRepository.save(restored);

        world.setSceneJson(source.getSceneJson());
        world.setCurrentSceneVersion(next);
        worldRepository.save(world);

        auditService.log("SCENE_RESTORED", "GameWorld", worldId, projectId,
                "Restored v" + versionNumber + " as v" + next);
        activityPublisher.project(projectId, "SCENE_RESTORED", "SceneVersion", restored.getId());
        return new Dtos.SceneSnapshotDto(worldId, next, source.getSceneJson(), restored.getLabel(), Instant.now());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> portableExport(Long projectId, Long worldId) {
        GameProject project = projectService.requireProject(projectId);
        accessService.requireRead(project, currentUserService.require());
        GameWorld world = designService.requireWorld(projectId, worldId);
        Map<String, Object> export = new LinkedHashMap<>();
        export.put("format", "gameverse.scene.portable.v1");
        export.put("exportedAt", Instant.now().toString());
        export.put("world", Map.of("id", world.getId(), "name", world.getName(), "biome", String.valueOf(world.getBiome())));
        try {
            JsonNode scene = world.getSceneJson() == null
                    ? objectMapper.readTree(sceneTemplates.defaultScene(world.getName(), world.getBiome(),
                    world.getThumbnailColor()))
                    : objectMapper.readTree(world.getSceneJson());
            export.put("scene", scene);
        } catch (Exception e) {
            throw ApiException.badRequest("Stored scene is not valid JSON and cannot be exported");
        }
        export.put("note", "This is the portable scene document. Use the browser 3D editor for GLB export via glTF exporter.");
        return export;
    }

    private void validate(String json) {
        try {
            JsonNode node = objectMapper.readTree(json);
            if (node == null || !node.isObject()) {
                throw ApiException.badRequest("Scene JSON must be an object");
            }
            if (node.has("objects") && !node.get("objects").isArray()) {
                throw ApiException.badRequest("Scene objects must be an array");
            }
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            throw ApiException.badRequest("Scene JSON is invalid: " + e.getMessage());
        }
    }
}
