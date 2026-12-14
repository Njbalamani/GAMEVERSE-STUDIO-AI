package com.gameverse.studio.web;

import com.gameverse.studio.domain.Enums;
import com.gameverse.studio.service.ReleaseService;
import com.gameverse.studio.web.dto.Dtos;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}")
public class ReleaseController {

    private final ReleaseService releaseService;

    public ReleaseController(ReleaseService releaseService) {
        this.releaseService = releaseService;
    }

    @GetMapping("/builds")
    public List<Dtos.BuildDto> builds(@PathVariable Long projectId) {
        return releaseService.listBuilds(projectId);
    }

    @PostMapping("/builds")
    public Dtos.BuildDto createBuild(@PathVariable Long projectId,
                                     @Valid @RequestBody Dtos.BuildRequest request) {
        return releaseService.createBuild(projectId, request);
    }

    @PatchMapping("/builds/{buildId}/status")
    public Dtos.BuildDto updateBuildStatus(@PathVariable Long projectId, @PathVariable Long buildId,
                                           @RequestParam Enums.BuildStatus status) {
        return releaseService.updateBuildStatus(projectId, buildId, status);
    }

    @GetMapping("/releases")
    public List<Dtos.ReleaseDto> releases(@PathVariable Long projectId) {
        return releaseService.listReleases(projectId);
    }

    @PostMapping("/releases")
    public Dtos.ReleaseDto createRelease(@PathVariable Long projectId,
                                         @Valid @RequestBody Dtos.ReleaseRequest request) {
        return releaseService.createRelease(projectId, request);
    }

    @PatchMapping("/releases/{releaseId}")
    public Dtos.ReleaseDto transition(@PathVariable Long projectId, @PathVariable Long releaseId,
                                      @Valid @RequestBody Dtos.ReleaseUpdateRequest request) {
        return releaseService.transition(projectId, releaseId, request);
    }
}
