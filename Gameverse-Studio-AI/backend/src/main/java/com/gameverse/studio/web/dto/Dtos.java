package com.gameverse.studio.web.dto;

import com.gameverse.studio.domain.Enums;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class Dtos {

    private Dtos() {
    }

    public record MessageResponse(String message) {
    }

    public record RegisterRequest(
            @NotBlank @Size(min = 3, max = 40) String username,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, max = 120) String password,
            @Size(max = 120) String displayName,
            @Size(max = 120) String title,
            String role) {
    }

    public record LoginRequest(@NotBlank String usernameOrEmail, @NotBlank String password) {
    }

    public record UserDto(Long id, String username, String email, String displayName, String title,
                          String avatarColor, List<String> roles, boolean enabled, Instant createdAt) {
    }

    public record AuthResponse(String token, Instant expiresAt, UserDto user) {
    }

    public record ProjectRequest(
            @NotBlank @Size(max = 160) String name,
            @Size(max = 80) String slug,
            @Size(max = 80) String genre,
            @Size(max = 240) String platforms,
            @Size(max = 4000) String summary,
            Enums.ProjectStatus status,
            @Size(max = 20) String accentColor,
            @Size(max = 160) String targetEngine) {
    }

    public record ProjectDto(Long id, String name, String slug, String genre, String platforms, String summary,
                             String status, String accentColor, String targetEngine, String createdBy,
                             Instant createdAt, Instant updatedAt, long memberCount, long documentCount,
                             long levelCount, long assetCount, long openBugs, long openBugsCritical) {
    }

    public record MemberRequest(@NotBlank String usernameOrEmail, @NotNull Enums.ProjectRole role) {
    }

    public record MemberDto(Long id, Long userId, String username, String displayName, String email,
                            String projectRole, String avatarColor) {
    }

    public record ProjectDetailDto(ProjectDto project, List<MemberDto> members, Map<String, Long> counts) {
    }

    public record ProjectOverviewDto(List<ProjectDto> projects, Map<String, Long> metrics) {
    }

    public record DocumentRequest(
            @NotNull Enums.DocumentType type,
            @NotBlank @Size(max = 240) String title,
            @Size(max = 200000) String content,
            @Size(max = 8000) String summary) {
    }

    public record DocumentDto(Long id, Long projectId, String type, String title, String content, String summary,
                              int revision, String createdBy, Instant createdAt, Instant updatedAt) {
    }

    public record DocumentRevisionDto(Long id, Long documentId, int revision, String title, String content,
                                      String summary, String editedBy, Instant createdAt) {
    }

    public record CharacterRequest(
            @NotBlank @Size(max = 160) String name,
            @Size(max = 120) String role,
            @Size(max = 120) String archetype,
            @Size(max = 20000) String biography,
            @Size(max = 20000) String appearance,
            @Size(max = 20000) String personality,
            @Size(max = 20000) String dialogueStyle,
            @Size(max = 400) String tags,
            Integer affinity,
            Long portraitAssetId,
            @Size(max = 20) String accentColor) {
    }

    public record CharacterDto(Long id, Long projectId, String name, String role, String archetype, String biography,
                               String appearance, String personality, String dialogueStyle, String tags,
                               Integer affinity, Long portraitAssetId, String accentColor,
                               Instant createdAt, Instant updatedAt) {
    }

    public record WorldRequest(
            @NotBlank @Size(max = 160) String name,
            @Size(max = 120) String biome,
            @Size(max = 20000) String description,
            @Size(max = 20000) String lore,
            Double gravity,
            Boolean daylightCycle,
            @Size(max = 4000000) String sceneJson,
            @Size(max = 20) String thumbnailColor) {
    }

    public record WorldDto(Long id, Long projectId, String name, String biome, String description, String lore,
                           Double gravity, Boolean daylightCycle, String sceneJson, String thumbnailColor,
                           Integer currentSceneVersion, Instant createdAt, Instant updatedAt) {
    }

    public record SceneSaveRequest(@NotBlank @Size(max = 4000000) String sceneJson, @Size(max = 240) String label) {
    }

    public record SceneVersionDto(Long id, int versionNumber, String label, String createdBy, Instant createdAt) {
    }

    public record SceneSnapshotDto(Long worldId, int version, String sceneJson, String label, Instant updatedAt) {
    }

    public record LevelRequest(
            @NotBlank @Size(max = 160) String name,
            @NotBlank @Size(max = 60) String code,
            Long worldId,
            @Size(max = 20000) String environment,
            Enums.LevelDifficulty difficulty,
            @Size(max = 20000) String objectivesJson,
            @Size(max = 20000) String spawnPointsJson,
            @Size(max = 20000) String checkpointsJson,
            @Size(max = 4000) String dependencies,
            @Size(max = 20000) String playtestSummary) {
    }

    public record LevelDto(Long id, Long projectId, Long worldId, String worldName, String name, String code,
                           String environment, String difficulty, String objectivesJson, String spawnPointsJson,
                           String checkpointsJson, String dependencies, String playtestSummary, String approvalStatus,
                           int version, Instant createdAt, Instant updatedAt) {
    }

    public record ApprovalRequest(@NotNull Enums.ApprovalStatus status, @Size(max = 4000) String notes,
                                  @Size(max = 20000) String playtestSummary) {
    }

    public record AssetUpdateRequest(
            @Size(max = 200) String name,
            Enums.AssetType type,
            @Size(max = 20000) String description,
            @Size(max = 500) String tags) {
    }

    public record AssetReviewRequest(@NotNull Enums.AssetStatus status, @Size(max = 4000) String notes) {
    }

    public record AssetDto(Long id, Long projectId, String name, String type, String description, String tags,
                           String mimeType, Long fileSize, String status, int currentVersion, String approvalNotes,
                           String approvedBy, String previewUrl, String downloadUrl, Instant createdAt, Instant updatedAt) {
    }

    public record AssetVersionDto(Long id, int versionNumber, String mimeType, Long fileSize, String notes,
                                  String checksum, String createdBy, String contentUrl, Instant createdAt) {
    }

    public record DependencyRequest(@NotNull Long dependsOnAssetId, Enums.DependencyKind kind,
                                    @Size(max = 400) String notes) {
    }

    public record DependencyDto(Long id, Long assetId, Long dependsOnAssetId, String dependsOnAssetName,
                                String kind, String notes) {
    }

    public record SemanticSearchRequest(@NotBlank @Size(max = 500) String query) {
    }

    public record SemanticMatch(Long assetId, String name, String type, double score) {
    }

    public record SemanticSearchResponse(String query, List<SemanticMatch> matches, String modelName,
                                         String modelVersion, Double confidence, String mode) {
    }

    public record NarrativeRequest(
            @NotNull Enums.NarrativeKind kind,
            @NotBlank @Size(max = 240) String title,
            @Size(max = 200000) String content,
            Long characterId,
            Enums.NarrativeStatus status) {
    }

    public record NarrativeDto(Long id, Long projectId, Long characterId, String characterName, String kind,
                               String title, String content, String status, Long aiAnalysisId, String reviewerNotes,
                               String createdBy, Instant createdAt, Instant updatedAt) {
    }

    public record ReviewRequest(@NotNull Enums.NarrativeStatus status, @Size(max = 4000) String reviewerNotes) {
    }

    public record QuestRequest(
            @NotBlank @Size(max = 240) String title,
            @Size(max = 20000) String description,
            Long levelId,
            @Size(max = 20000) String objectivesJson,
            @Size(max = 4000) String rewards,
            Enums.QuestStatus status,
            Long narrativeRecordId) {
    }

    public record QuestDto(Long id, Long projectId, Long levelId, String levelName, String title, String description,
                           String objectivesJson, String rewards, String status, Long narrativeRecordId,
                           Instant createdAt, Instant updatedAt) {
    }

    public record AiGenerateRequest(
            @NotNull Enums.NarrativeKind kind,
            @NotBlank @Size(max = 240) String title,
            @NotBlank @Size(max = 4000) String prompt,
            Long characterId,
            @Size(max = 20000) String loreContext) {
    }

    public record GeneratedNarrativeDto(NarrativeDto narrative, AiResultDto analysis) {
    }

    public record TestCaseRequest(
            @NotBlank @Size(max = 240) String name,
            @Size(max = 20000) String description,
            Enums.TestCategory category,
            @Size(max = 20000) String stepsJson,
            @Size(max = 8000) String expectedResult,
            Enums.TestPriority priority,
            Boolean automated) {
    }

    public record TestCaseDto(Long id, Long projectId, String name, String description, String category,
                              String stepsJson, String expectedResult, String priority, boolean automated,
                              boolean active, Instant createdAt, Instant updatedAt) {
    }

    public record ExecutionRequest(
            @NotNull Long testCaseId,
            Long buildId,
            @NotNull Enums.ExecutionStatus status,
            Long durationMs,
            @Size(max = 8000) String notes,
            @Size(max = 120) String environment,
            @Size(max = 120) String executedBy) {
    }

    public record ExecutionDto(Long id, Long testCaseId, String testCaseName, Long buildId, String buildVersion,
                               String status, String executedBy, Instant executedAt, Long durationMs, String notes,
                               String environment) {
    }

    public record BugRequest(
            @NotBlank @Size(max = 240) String title,
            @Size(max = 20000) String description,
            Enums.BugSeverity severity,
            Enums.BugStatus status,
            @Size(max = 80) String category,
            @Size(max = 120) String assignee,
            Long levelId,
            Long buildId,
            @Size(max = 120) String reporter) {
    }

    public record BugDto(Long id, Long projectId, Long levelId, String levelName, Long buildId, String buildVersion,
                         String title, String description, String severity, String status, String category,
                         String reporter, String assignee, String aiCategory, Double aiConfidence,
                         Instant createdAt, Instant updatedAt) {
    }

    public record CrashRequest(
            Long buildId,
            @Size(max = 80) String platform,
            @NotBlank @Size(max = 200000) String stackTrace,
            @Size(max = 40) String signal,
            Instant occurredAt,
            @Size(max = 80) String ingestedFrom) {
    }

    public record CrashDto(Long id, Long projectId, Long buildId, String buildVersion, String platform,
                           String stackTrace, String signal, Instant occurredAt, String ingestedFrom,
                           String aiSummary, Double aiConfidence, Instant createdAt) {
    }

    public record BuildRequest(
            @NotBlank @Size(max = 80) String version,
            @NotNull Enums.BuildChannel channel,
            @Size(max = 80) String platform,
            Enums.BuildStatus status,
            @Size(max = 600) String artifactUrl,
            @Size(max = 80) String commitHash,
            @Size(max = 80) String buildSystem,
            @Size(max = 8000) String notes) {
    }

    public record BuildDto(Long id, Long projectId, String version, String channel, String platform, String status,
                           String artifactUrl, String commitHash, String buildSystem, String notes,
                           String createdBy, Instant createdAt) {
    }

    public record ReleaseRequest(
            Long buildId,
            @NotBlank @Size(max = 80) String version,
            Enums.BuildChannel channel,
            @Size(max = 20000) String releaseNotes,
            @Size(max = 8000) String rollbackNotes) {
    }

    public record ReleaseUpdateRequest(
            @NotNull Enums.ReleaseStatus status,
            @Size(max = 20000) String releaseNotes,
            @Size(max = 8000) String rollbackNotes,
            @Size(max = 120) String approvedBy) {
    }

    public record ReleaseDto(Long id, Long projectId, Long buildId, String buildVersion, String version, String channel,
                             String status, String releaseNotes, String rollbackNotes, String approvedBy,
                             Instant deployedAt, Instant createdAt, Instant updatedAt) {
    }

    public record BuildWebhookRequest(
            @NotNull Long projectId,
            @NotBlank @Size(max = 80) String version,
            @NotNull Enums.BuildChannel channel,
            @Size(max = 80) String platform,
            @NotNull Enums.BuildStatus status,
            @Size(max = 600) String artifactUrl,
            @Size(max = 80) String commitHash,
            @Size(max = 80) String buildSystem,
            @Size(max = 8000) String notes) {
    }

    public record MetricRequest(
            Instant capturedAt,
            Enums.MetricSource source,
            int concurrentPlayers,
            int activeSessions,
            double avgLatencyMs,
            double p95LatencyMs,
            Enums.ServerHealth serverHealth,
            double matchmakingAvgMs,
            double errorRate,
            int incidents) {
    }

    public record MetricDto(Long id, Long projectId, Instant capturedAt, String source, int concurrentPlayers,
                            int activeSessions, double avgLatencyMs, double p95LatencyMs, String serverHealth,
                            double matchmakingAvgMs, double errorRate, int incidents) {
    }

    public record TelemetrySummary(boolean synthetic, long samples, int latestConcurrent, int peakConcurrent,
                                   double avgLatencyMs, double avgErrorRate, String latestHealth,
                                   List<MetricDto> series, Map<String, Long> healthDistribution) {
    }

    public record SummarizeRequest(@NotBlank @Size(max = 200000) String text, Long projectId, Long documentId) {
    }

    public record AssetClassifyRequest(Long projectId, @NotBlank String name, String description,
                                       String mimeType, String tags) {
    }

    public record BugClassifyRequest(Long projectId, Long bugId, @NotBlank String title, String description) {
    }

    public record CrashAnalyzeRequest(Long projectId, Long crashId, @NotBlank String stackTrace, String platform) {
    }

    public record NarrativeCheckRequest(Long projectId, @NotBlank String text, String loreContext) {
    }

    public record ReleaseRiskRequest(Long projectId, Long buildId, String notes) {
    }

    public record AssistantRequest(Long projectId, @NotBlank @Size(max = 4000) String message) {
    }

    public record AiResultDto(Long analysisId, String type, String modelName, String modelVersion, Double confidence,
                              Map<String, Object> output, Instant createdAt) {
    }

    public record AssistantResponse(String answer, List<String> suggestions, List<Map<String, Object>> citations,
                                    String modelName, String modelVersion, Double confidence, Long analysisId) {
    }

    public record AuditDto(Long id, String actor, String action, String entityType, String entityId, String detail,
                           Long projectId, String ip, Instant createdAt) {
    }

    public record AnalysisDto(Long id, Long projectId, String type, String modelName, String modelVersion,
                              Double confidence, String outputJson, String createdBy, Instant createdAt) {
    }
}

