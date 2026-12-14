package com.gameverse.studio.web;

import com.gameverse.studio.domain.Enums;
import com.gameverse.studio.service.TestingService;
import com.gameverse.studio.web.dto.Dtos;
import jakarta.validation.Valid;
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
@RequestMapping("/api/projects/{projectId}")
public class TestingController {

    private final TestingService testingService;

    public TestingController(TestingService testingService) {
        this.testingService = testingService;
    }

    @GetMapping("/test-cases")
    public List<Dtos.TestCaseDto> testCases(@PathVariable Long projectId) {
        return testingService.listTestCases(projectId);
    }

    @PostMapping("/test-cases")
    public Dtos.TestCaseDto createTestCase(@PathVariable Long projectId,
                                           @Valid @RequestBody Dtos.TestCaseRequest request) {
        return testingService.createTestCase(projectId, request);
    }

    @PutMapping("/test-cases/{testCaseId}")
    public Dtos.TestCaseDto updateTestCase(@PathVariable Long projectId, @PathVariable Long testCaseId,
                                           @Valid @RequestBody Dtos.TestCaseRequest request) {
        return testingService.updateTestCase(projectId, testCaseId, request);
    }

    @GetMapping("/test-executions")
    public List<Dtos.ExecutionDto> executions(@PathVariable Long projectId) {
        return testingService.listExecutions(projectId);
    }

    @PostMapping("/test-executions")
    public Dtos.ExecutionDto recordExecution(@PathVariable Long projectId,
                                             @Valid @RequestBody Dtos.ExecutionRequest request) {
        return testingService.recordExecution(projectId, request);
    }

    @GetMapping("/bugs")
    public List<Dtos.BugDto> bugs(@PathVariable Long projectId,
                                  @RequestParam(required = false) Enums.BugStatus status,
                                  @RequestParam(required = false) Enums.BugSeverity severity) {
        return testingService.listBugs(projectId, status, severity);
    }

    @PostMapping("/bugs")
    public Dtos.BugDto createBug(@PathVariable Long projectId, @Valid @RequestBody Dtos.BugRequest request) {
        return testingService.createBug(projectId, request);
    }

    @PutMapping("/bugs/{bugId}")
    public Dtos.BugDto updateBug(@PathVariable Long projectId, @PathVariable Long bugId,
                                 @Valid @RequestBody Dtos.BugRequest request) {
        return testingService.updateBug(projectId, bugId, request);
    }

    @GetMapping("/crashes")
    public List<Dtos.CrashDto> crashes(@PathVariable Long projectId) {
        return testingService.listCrashes(projectId);
    }

    @PostMapping("/crashes")
    public Dtos.CrashDto ingestCrash(@PathVariable Long projectId,
                                     @Valid @RequestBody Dtos.CrashRequest request) {
        return testingService.ingestCrash(projectId, request);
    }

    @GetMapping("/readiness")
    public Map<String, Object> readiness(@PathVariable Long projectId) {
        return testingService.readiness(projectId);
    }

    @GetMapping("/testing/overview")
    public Map<String, Object> overview(@PathVariable Long projectId) {
        return testingService.overview(projectId);
    }
}
