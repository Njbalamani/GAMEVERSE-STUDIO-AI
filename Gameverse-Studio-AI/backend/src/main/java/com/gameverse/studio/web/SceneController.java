package com.gameverse.studio.web;

import com.gameverse.studio.service.SceneService;
import com.gameverse.studio.web.dto.Dtos;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/projects/{projectId}/worlds/{worldId}")
public class SceneController {

    private final SceneService sceneService;

    public SceneController(SceneService sceneService) {
        this.sceneService = sceneService;
    }

    @GetMapping("/scene")
    public Dtos.SceneSnapshotDto scene(@PathVariable Long projectId, @PathVariable Long worldId) {
        return sceneService.getScene(projectId, worldId);
    }

    @PutMapping("/scene")
    public Dtos.SceneSnapshotDto save(@PathVariable Long projectId, @PathVariable Long worldId,
                                      @Valid @RequestBody Dtos.SceneSaveRequest request) {
        return sceneService.saveScene(projectId, worldId, request);
    }

    @GetMapping("/scene/versions")
    public List<Dtos.SceneVersionDto> versions(@PathVariable Long projectId, @PathVariable Long worldId) {
        return sceneService.versions(projectId, worldId);
    }

    @PostMapping("/scene/versions/{versionNumber}/restore")
    public Dtos.SceneSnapshotDto restore(@PathVariable Long projectId, @PathVariable Long worldId,
                                         @PathVariable int versionNumber) {
        return sceneService.restore(projectId, worldId, versionNumber);
    }

    @GetMapping("/export")
    public Map<String, Object> export(@PathVariable Long projectId, @PathVariable Long worldId) {
        return sceneService.portableExport(projectId, worldId);
    }
}
