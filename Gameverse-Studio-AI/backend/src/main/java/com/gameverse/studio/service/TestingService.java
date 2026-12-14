package com.gameverse.studio.service;

import com.gameverse.studio.domain.AIAnalysis;
import com.gameverse.studio.domain.BugReport;
import com.gameverse.studio.domain.BuildRecord;
import com.gameverse.studio.domain.CrashReport;
import com.gameverse.studio.domain.Enums;
import com.gameverse.studio.domain.GameLevel;
import com.gameverse.studio.domain.GameProject;
import com.gameverse.studio.domain.TestCase;
import com.gameverse.studio.domain.TestExecution;
import com.gameverse.studio.domain.User;
import com.gameverse.studio.repository.BugReportRepository;
import com.gameverse.studio.repository.BuildRecordRepository;
import com.gameverse.studio.repository.CrashReportRepository;
import com.gameverse.studio.repository.GameLevelRepository;
import com.gameverse.studio.repository.TestCaseRepository;
import com.gameverse.studio.repository.TestExecutionRepository;
import com.gameverse.studio.security.CurrentUserService;
import com.gameverse.studio.web.ApiException;
import com.gameverse.studio.web.dto.Dtos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class TestingService {

    private final TestCaseRepository testCaseRepository;
    private final TestExecutionRepository executionRepository;
    private final BugReportRepository bugRepository;
    private final CrashReportRepository crashRepository;
    private final BuildRecordRepository buildRepository;
    private final GameLevelRepository levelRepository;
    private final ProjectService projectService;
    private final ProjectAccessService accessService;
    private final CurrentUserService currentUserService;
    private final AuditService auditService;
    private final ActivityPublisher activityPublisher;

    public TestingService(TestCaseRepository testCaseRepository, TestExecutionRepository executionRepository,
                          BugReportRepository bugRepository, CrashReportRepository crashRepository,
                          BuildRecordRepository buildRepository, GameLevelRepository levelRepository,
                          ProjectService projectService, ProjectAccessService accessService,
                          CurrentUserService currentUserService, AuditService auditService,
                          ActivityPublisher activityPublisher) {
        this.testCaseRepository = testCaseRepository;
        this.executionRepository = executionRepository;
        this.bugRepository = bugRepository;
        this.crashRepository = crashRepository;
        this.buildRepository = buildRepository;
        this.levelRepository = levelRepository;
        this.projectService = projectService;
        this.accessService = accessService;
        this.currentUserService = currentUserService;
        this.auditService = auditService;
        this.activityPublisher = activityPublisher;
    }

    @Transactional(readOnly = true)
    public List<Dtos.TestCaseDto> listTestCases(Long projectId) {
        GameProject project = projectService.requireProject(projectId);
        accessService.requireRead(project, currentUserService.require());
        return testCaseRepository.findByProjectIdOrderByUpdatedAtDesc(projectId).stream()
                .map(this::toTestCaseDto).toList();
    }

    @Transactional
    public Dtos.TestCaseDto createTestCase(Long projectId, Dtos.TestCaseRequest request) {
        GameProject project = projectService.requireProject(projectId);
        accessService.requireContributor(project, currentUserService.require());
        TestCase testCase = new TestCase();
        testCase.setProject(project);
        applyTestCase(testCase, request);
        testCase = testCaseRepository.save(testCase);
        auditService.log("TEST_CASE_CREATED", "TestCase", testCase.getId(), projectId, testCase.getName());
        activityPublisher.project(projectId, "TEST_CASE_CREATED", "TestCase", testCase.getId());
        return toTestCaseDto(testCase);
    }

    @Transactional
    public Dtos.TestCaseDto updateTestCase(Long projectId, Long testCaseId, Dtos.TestCaseRequest request) {
        GameProject project = projectService.requireProject(projectId);
        accessService.requireContributor(project, currentUserService.require());
        TestCase testCase = testCaseRepository.findByIdAndProjectId(testCaseId, projectId)
                .orElseThrow(() -> ApiException.notFound("Test case not found"));
        applyTestCase(testCase, request);
        testCase = testCaseRepository.save(testCase);
        auditService.log("TEST_CASE_UPDATED", "TestCase", testCase.getId(), projectId, testCase.getName());
        activityPublisher.project(projectId, "TEST_CASE_UPDATED", "TestCase", testCase.getId());
        return toTestCaseDto(testCase);
    }

    private void applyTestCase(TestCase testCase, Dtos.TestCaseRequest request) {
        testCase.setName(request.name().trim());
        testCase.setDescription(request.description());
        testCase.setCategory(request.category() == null ? Enums.TestCategory.FUNCTIONAL : request.category());
        testCase.setStepsJson(request.stepsJson());
        testCase.setExpectedResult(request.expectedResult());
        testCase.setPriority(request.priority() == null ? Enums.TestPriority.MEDIUM : request.priority());
        testCase.setAutomated(Boolean.TRUE.equals(request.automated()));
    }

    @Transactional(readOnly = true)
    public List<Dtos.ExecutionDto> listExecutions(Long projectId) {
        GameProject project = projectService.requireProject(projectId);
        accessService.requireRead(project, currentUserService.require());
        return executionRepository.findByProject(projectId).stream().map(this::toExecutionDto).toList();
    }

    @Transactional
    public Dtos.ExecutionDto recordExecution(Long projectId, Dtos.ExecutionRequest request) {
        GameProject project = projectService.requireProject(projectId);
        User user = currentUserService.require();
        accessService.requireContributor(project, user);
        TestCase testCase = testCaseRepository.findByIdAndProjectId(request.testCaseId(), projectId)
                .orElseThrow(() -> ApiException.badRequest("Test case does not belong to this project"));
        TestExecution execution = new TestExecution();
        execution.setTestCase(testCase);
        if (request.buildId() != null) {
            execution.setBuild(requireBuild(projectId, request.buildId()));
        }
        execution.setStatus(request.status());
        execution.setExecutedBy(request.executedBy() == null || request.executedBy().isBlank()
                ? user.getUsername() : request.executedBy());
        execution.setExecutedAt(Instant.now());
        execution.setDurationMs(request.durationMs());
        execution.setNotes(request.notes());
        execution.setEnvironment(request.environment());
        execution = executionRepository.save(execution);
        auditService.log("TEST_EXECUTED", "TestExecution", execution.getId(), projectId,
                testCase.getName() + " -> " + request.status());
        activityPublisher.project(projectId, "TEST_EXECUTED", "TestExecution", execution.getId());
        return toExecutionDto(execution);
    }

    @Transactional(readOnly = true)
    public List<Dtos.BugDto> listBugs(Long projectId, Enums.BugStatus status, Enums.BugSeverity severity) {
        GameProject project = projectService.requireProject(projectId);
        accessService.requireRead(project, currentUserService.require());
        return bugRepository.findByProjectIdOrderByCreatedAtDesc(projectId).stream()
                .filter(b -> status == null || b.getStatus() == status)
                .filter(b -> severity == null || b.getSeverity() == severity)
                .map(this::toBugDto).toList();
    }

    @Transactional
    public Dtos.BugDto createBug(Long projectId, Dtos.BugRequest request) {
        GameProject project = projectService.requireProject(projectId);
        User user = currentUserService.require();
        accessService.requireContributor(project, user);
        BugReport bug = new BugReport();
        bug.setProject(project);
        applyBug(bug, projectId, request, user);
        bug = bugRepository.save(bug);
        auditService.log("BUG_REPORTED", "BugReport", bug.getId(), projectId, bug.getTitle());
        activityPublisher.project(projectId, "BUG_REPORTED", "BugReport", bug.getId());
        return toBugDto(bug);
    }

    @Transactional
    public Dtos.BugDto updateBug(Long projectId, Long bugId, Dtos.BugRequest request) {
        GameProject project = projectService.requireProject(projectId);
        User user = currentUserService.require();
        accessService.requireContributor(project, user);
        BugReport bug = requireBug(projectId, bugId);
        applyBug(bug, projectId, request, user);
        bug = bugRepository.save(bug);
        auditService.log("BUG_UPDATED", "BugReport", bug.getId(), projectId,
                request.status() == null ? "metadata" : "status " + request.status());
        activityPublisher.project(projectId, "BUG_UPDATED", "BugReport", bug.getId());
        return toBugDto(bug);
    }

    @Transactional
    public Dtos.BugDto applyBugAi(Long projectId, Long bugId, String category, Double confidence) {
        BugReport bug = requireBug(projectId, bugId);
        bug.setAiCategory(category);
        bug.setAiConfidence(confidence);
        bug = bugRepository.save(bug);
        auditService.logAs("ai-service", "BUG_AI_CLASSIFIED", "BugReport", bugId, projectId,
                "AI category " + category + " (confidence " + confidence + ")");
        activityPublisher.project(projectId, "BUG_AI_CLASSIFIED", "BugReport", bugId);
        return toBugDto(bug);
    }

    private void applyBug(BugReport bug, Long projectId, Dtos.BugRequest request, User user) {
        bug.setTitle(request.title().trim());
        bug.setDescription(request.description());
        bug.setSeverity(request.severity() == null ? Enums.BugSeverity.MEDIUM : request.severity());
        bug.setStatus(request.status() == null ? Enums.BugStatus.OPEN : request.status());
        bug.setCategory(request.category());
        bug.setAssignee(request.assignee());
        bug.setReporter(request.reporter() == null || request.reporter().isBlank()
                ? user.getUsername() : request.reporter());
        if (request.levelId() != null) {
            GameLevel level = levelRepository.findByIdAndProjectId(request.levelId(), projectId)
                    .orElseThrow(() -> ApiException.badRequest("Level does not belong to this project"));
            bug.setLevel(level);
        } else {
            bug.setLevel(null);
        }
        if (request.buildId() != null) {
            bug.setBuild(requireBuild(projectId, request.buildId()));
        } else {
            bug.setBuild(null);
        }
    }

    @Transactional(readOnly = true)
    public List<Dtos.CrashDto> listCrashes(Long projectId) {
        GameProject project = projectService.requireProject(projectId);
        accessService.requireRead(project, currentUserService.require());
        return crashRepository.findByProjectIdOrderByOccurredAtDesc(projectId).stream()
                .map(this::toCrashDto).toList();
    }

    @Transactional
    public Dtos.CrashDto ingestCrash(Long projectId, Dtos.CrashRequest request) {
        GameProject project = projectService.requireProject(projectId);
        User user = currentUserService.require();
        accessService.requireContributor(project, user);
        CrashReport crash = new CrashReport();
        crash.setProject(project);
        if (request.buildId() != null) {
            crash.setBuild(requireBuild(projectId, request.buildId()));
        }
        crash.setPlatform(request.platform());
        crash.setStackTrace(request.stackTrace());
        crash.setSignal(request.signal());
        crash.setOccurredAt(request.occurredAt() == null ? Instant.now() : request.occurredAt());
        crash.setIngestedFrom(request.ingestedFrom() == null || request.ingestedFrom().isBlank()
                ? "staff-upload" : request.ingestedFrom());
        crash = crashRepository.save(crash);
        auditService.log("CRASH_INGESTED", "CrashReport", crash.getId(), projectId,
                "Crash ingested from " + crash.getIngestedFrom());
        activityPublisher.project(projectId, "CRASH_INGESTED", "CrashReport", crash.getId());
        return toCrashDto(crash);
    }

    @Transactional
    public Dtos.CrashDto applyCrashAi(Long projectId, Long crashId, String summary, Double confidence) {
        CrashReport crash = requireCrash(projectId, crashId);
        crash.setAiSummary(summary);
        crash.setAiConfidence(confidence);
        crash = crashRepository.save(crash);
        auditService.logAs("ai-service", "CRASH_AI_ANALYZED", "CrashReport", crashId, projectId,
                "AI crash summary stored");
        return toCrashDto(crash);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> overview(Long projectId) {
        GameProject project = projectService.requireProject(projectId);
        accessService.requireRead(project, currentUserService.require());
        List<TestCase> testCases = testCaseRepository.findByProjectIdOrderByUpdatedAtDesc(projectId);
        List<TestExecution> executions = executionRepository.findByProject(projectId);
        List<BugReport> bugs = bugRepository.findByProjectIdOrderByCreatedAtDesc(projectId);
        List<CrashReport> crashes = crashRepository.findByProjectIdOrderByOccurredAtDesc(projectId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("testCases", testCases.size());
        result.put("automatedTestCases", testCases.stream().filter(TestCase::isAutomated).count());
        result.put("executions", executions.size());
        Map<String, Long> executionStatus = new LinkedHashMap<>();
        for (Enums.ExecutionStatus status : Enums.ExecutionStatus.values()) {
            executionStatus.put(status.name(), executions.stream().filter(e -> e.getStatus() == status).count());
        }
        result.put("executionStatus", executionStatus);
        Map<String, Long> bugStatus = new LinkedHashMap<>();
        for (Enums.BugStatus status : Enums.BugStatus.values()) {
            bugStatus.put(status.name(), bugs.stream().filter(b -> b.getStatus() == status).count());
        }
        result.put("bugStatus", bugStatus);
        Map<String, Long> bugSeverity = new LinkedHashMap<>();
        for (Enums.BugSeverity severity : Enums.BugSeverity.values()) {
            bugSeverity.put(severity.name(), bugs.stream().filter(b -> b.getSeverity() == severity).count());
        }
        result.put("bugSeverity", bugSeverity);
        result.put("crashes", crashes.size());
        result.put("aiClassifiedBugs", bugs.stream().filter(b -> b.getAiCategory() != null).count());
        result.put("readiness", readiness(projectId));
        return result;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> readiness(Long projectId) {
        GameProject project = projectService.requireProject(projectId);
        accessService.requireRead(project, currentUserService.require());
        List<TestExecution> executions = executionRepository.findByProject(projectId);
        long passed = executions.stream().filter(e -> e.getStatus() == Enums.ExecutionStatus.PASSED).count();
        long failed = executions.stream().filter(e -> e.getStatus() == Enums.ExecutionStatus.FAILED).count();
        long total = executions.size();
        long openBugs = bugRepository.countByProjectIdAndStatus(projectId, Enums.BugStatus.OPEN);
        long criticalOpen = bugRepository.countByProjectIdAndStatusAndSeverityIn(projectId, Enums.BugStatus.OPEN,
                List.of(Enums.BugSeverity.CRITICAL, Enums.BugSeverity.BLOCKER));
        long crashCount = crashRepository.countByProjectId(projectId);
        Instant weekAgo = Instant.now().minus(7, ChronoUnit.DAYS);
        long recentCrashes = crashRepository.findByProjectIdOrderByOccurredAtDesc(projectId).stream()
                .filter(c -> c.getOccurredAt() != null && c.getOccurredAt().isAfter(weekAgo)).count();
        BuildRecord latestBuild = buildRepository.findByProjectIdOrderByCreatedAtDesc(projectId).stream()
                .max(Comparator.comparing(BuildRecord::getCreatedAt)).orElse(null);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("projectId", projectId);
        result.put("generatedAt", Instant.now().toString());
        result.put("executions", total);
        result.put("passed", passed);
        result.put("failed", failed);
        result.put("passRate", total == 0 ? null : Math.round((passed * 10000.0 / total)) / 100.0);
        result.put("openBugs", openBugs);
        result.put("criticalOpenBugs", criticalOpen);
        result.put("crashReports", crashCount);
        result.put("recentCrashes7d", recentCrashes);
        result.put("latestBuild", latestBuild == null ? null : Map.of(
                "id", latestBuild.getId(), "version", latestBuild.getVersion(), "status", latestBuild.getStatus().name()));
        if (total == 0) {
            result.put("status", "INSUFFICIENT_DATA");
            result.put("score", null);
            result.put("note", "No test executions have been recorded. Record real executions before judging release readiness.");
        } else {
            double score = 100.0 - (failed * 100.0 / Math.max(total, 1)) * 0.6
                    - criticalOpen * 12.0 - Math.min(recentCrashes, 10) * 2.0
                    - Math.max(0, openBugs - criticalOpen) * 0.5;
            score = Math.max(0, Math.min(100, Math.round(score * 100.0) / 100.0));
            String status;
            if (criticalOpen > 0 || score < 45) {
                status = "NOT_READY";
            } else if (score < 75) {
                status = "AT_RISK";
            } else {
                status = "LIKELY_READY";
            }
            result.put("score", score);
            result.put("status", status);
            result.put("note", "Heuristic readiness from recorded executions, bugs and crashes. Not a guarantee.");
        }
        return result;
    }

    public BugReport requireBug(Long projectId, Long bugId) {
        return bugRepository.findByIdAndProjectId(bugId, projectId)
                .orElseThrow(() -> ApiException.notFound("Bug report not found"));
    }

    public CrashReport requireCrash(Long projectId, Long crashId) {
        return crashRepository.findByIdAndProjectId(crashId, projectId)
                .orElseThrow(() -> ApiException.notFound("Crash report not found"));
    }

    private BuildRecord requireBuild(Long projectId, Long buildId) {
        return buildRepository.findByIdAndProjectId(buildId, projectId)
                .orElseThrow(() -> ApiException.badRequest("Build does not belong to this project"));
    }

    private Dtos.TestCaseDto toTestCaseDto(TestCase t) {
        return new Dtos.TestCaseDto(t.getId(), t.getProject().getId(), t.getName(), t.getDescription(),
                t.getCategory().name(), t.getStepsJson(), t.getExpectedResult(), t.getPriority().name(),
                t.isAutomated(), t.isActive(), t.getCreatedAt(), t.getUpdatedAt());
    }

    private Dtos.ExecutionDto toExecutionDto(TestExecution e) {
        return new Dtos.ExecutionDto(e.getId(), e.getTestCase().getId(), e.getTestCase().getName(),
                e.getBuild() == null ? null : e.getBuild().getId(),
                e.getBuild() == null ? null : e.getBuild().getVersion(),
                e.getStatus().name(), e.getExecutedBy(), e.getExecutedAt(), e.getDurationMs(), e.getNotes(),
                e.getEnvironment());
    }

    private Dtos.BugDto toBugDto(BugReport b) {
        return new Dtos.BugDto(b.getId(), b.getProject().getId(),
                b.getLevel() == null ? null : b.getLevel().getId(),
                b.getLevel() == null ? null : b.getLevel().getName(),
                b.getBuild() == null ? null : b.getBuild().getId(),
                b.getBuild() == null ? null : b.getBuild().getVersion(),
                b.getTitle(), b.getDescription(), b.getSeverity().name(), b.getStatus().name(), b.getCategory(),
                b.getReporter(), b.getAssignee(), b.getAiCategory(), b.getAiConfidence(),
                b.getCreatedAt(), b.getUpdatedAt());
    }

    private Dtos.CrashDto toCrashDto(CrashReport c) {
        return new Dtos.CrashDto(c.getId(), c.getProject().getId(),
                c.getBuild() == null ? null : c.getBuild().getId(),
                c.getBuild() == null ? null : c.getBuild().getVersion(),
                c.getPlatform(), c.getStackTrace(), c.getSignal(), c.getOccurredAt(), c.getIngestedFrom(),
                c.getAiSummary(), c.getAiConfidence(), c.getCreatedAt());
    }
}
