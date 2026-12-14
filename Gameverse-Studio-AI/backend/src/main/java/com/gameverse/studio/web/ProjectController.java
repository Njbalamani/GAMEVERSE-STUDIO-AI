package com.gameverse.studio.web;

import com.gameverse.studio.service.DashboardService;
import com.gameverse.studio.service.ProjectService;
import com.gameverse.studio.web.dto.Dtos;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ProjectController {

    private final ProjectService projectService;
    private final DashboardService dashboardService;

    public ProjectController(ProjectService projectService, DashboardService dashboardService) {
        this.projectService = projectService;
        this.dashboardService = dashboardService;
    }

    @GetMapping("/projects")
    public List<Dtos.ProjectDto> list() {
        return projectService.list();
    }

    @PostMapping("/projects")
    public Dtos.ProjectDto create(@Valid @RequestBody Dtos.ProjectRequest request) {
        return projectService.create(request);
    }

    @GetMapping("/projects/{projectId}")
    public Dtos.ProjectDetailDto detail(@PathVariable Long projectId) {
        return projectService.detail(projectId);
    }

    @PutMapping("/projects/{projectId}")
    public Dtos.ProjectDto update(@PathVariable Long projectId,
                                  @Valid @RequestBody Dtos.ProjectRequest request) {
        return projectService.update(projectId, request);
    }

    @DeleteMapping("/projects/{projectId}")
    public Dtos.MessageResponse archive(@PathVariable Long projectId) {
        return projectService.archive(projectId);
    }

    @GetMapping("/projects/{projectId}/members")
    public List<Dtos.MemberDto> members(@PathVariable Long projectId) {
        return projectService.members(projectId);
    }

    @PostMapping("/projects/{projectId}/members")
    public Dtos.MemberDto addMember(@PathVariable Long projectId,
                                    @Valid @RequestBody Dtos.MemberRequest request) {
        return projectService.addMember(projectId, request);
    }

    @DeleteMapping("/projects/{projectId}/members/{userId}")
    public Dtos.MessageResponse removeMember(@PathVariable Long projectId, @PathVariable Long userId) {
        return projectService.removeMember(projectId, userId);
    }

    @GetMapping("/projects/{projectId}/dashboard")
    public Map<String, Object> projectDashboard(@PathVariable Long projectId) {
        return dashboardService.projectDashboard(projectId);
    }

    @GetMapping("/projects/{projectId}/audit")
    public List<Dtos.AuditDto> audit(@PathVariable Long projectId,
                                     @RequestParam(required = false) Long unused) {
        return dashboardService.audit(projectId);
    }

    @GetMapping("/dashboard")
    public Map<String, Object> overview() {
        return dashboardService.overview();
    }

    @GetMapping("/audit")
    public List<Dtos.AuditDto> globalAudit() {
        return dashboardService.audit(null);
    }
}
