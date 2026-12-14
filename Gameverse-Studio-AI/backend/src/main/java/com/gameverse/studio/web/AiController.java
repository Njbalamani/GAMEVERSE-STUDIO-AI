package com.gameverse.studio.web;

import com.gameverse.studio.domain.Enums;
import com.gameverse.studio.service.AiService;
import com.gameverse.studio.service.AssetService;
import com.gameverse.studio.service.DesignService;
import com.gameverse.studio.service.MultiplayerService;
import com.gameverse.studio.service.ProjectService;
import com.gameverse.studio.service.ReleaseService;
import com.gameverse.studio.service.TestingService;
import com.gameverse.studio.security.CurrentUserService;
import com.gameverse.studio.web.dto.Dtos;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class AiController {

    private final AiService aiService;
    private final ProjectService projectService;
    private final DesignService designService;
    private final AssetService assetService;
    private final TestingService testingService;
    private final ReleaseService releaseService;
    private final MultiplayerService multiplayerService;
    private final CurrentUserService currentUserService;

    public AiController(AiService aiService, ProjectService projectService, DesignService designService,
                        AssetService assetService, TestingService testingService, ReleaseService releaseService,
                        MultiplayerService multiplayerService, CurrentUserService currentUserService) {
        this.aiService = aiService;
        this.projectService = projectService;
        this.designService = designService;
        this.assetService = assetService;
        this.testingService = testingService;
        this.releaseService = releaseService;
        this.multiplayerService = multiplayerService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/ai/health")
    public Map<String, Object> health() {
        return aiService.health();
    }

    @GetMapping("/ai/models")
    public Map<String, Object> models() {
        return aiService.models();
    }

    @GetMapping("/ai/evaluation")
    public Map<String, Object> evaluation() {
        return aiService.evaluation();
    }

    @GetMapping("/projects/{projectId}/ai/analyses")
    public List<Dtos.AnalysisDto> analyses(@PathVariable Long projectId) {
        requireProject(projectId);
        return aiService.analyses(projectId);
    }

    @PostMapping("/projects/{projectId}/ai/summarize")
    public Dtos.AiResultDto summarize(@PathVariable Long projectId,
                                      @Valid @RequestBody Dtos.SummarizeRequest request) {
        requireProject(projectId);
        Dtos.AiResultDto result = aiService.summarize(projectId, request.text());
        if (request.documentId() != null) {
            Object summary = result.output().get("summary");
            if (summary != null) {
                designService.applyDocumentSummary(projectId, request.documentId(), String.valueOf(summary),
                        currentUserService.username());
            }
        }
        return result;
    }

    @PostMapping("/projects/{projectId}/ai/classify-asset")
    public Dtos.AiResultDto classifyAsset(@PathVariable Long projectId,
                                          @Valid @RequestBody Dtos.AssetClassifyRequest request) {
        requireProject(projectId);
        return aiService.classifyAsset(projectId, request.name(), request.description(),
                request.mimeType(), request.tags());
    }

    @PostMapping("/projects/{projectId}/ai/semantic-assets")
    public Dtos.SemanticSearchResponse semanticAssets(@PathVariable Long projectId,
                                                      @Valid @RequestBody Dtos.SemanticSearchRequest request) {
        requireProject(projectId);
        List<Dtos.AssetDto> assets = assetService.list(projectId, null, null, null);
        Map<Long, Dtos.AssetDto> byId = new LinkedHashMap<>();
        List<Map<String, Object>> documents = new ArrayList<>();
        for (Dtos.AssetDto asset : assets) {
            byId.put(asset.id(), asset);
            Map<String, Object> doc = new LinkedHashMap<>();
            doc.put("id", asset.id());
            doc.put("name", asset.name());
            doc.put("type", asset.type());
            doc.put("tags", asset.tags());
            doc.put("text", String.join(" ",
                    nullSafe(asset.name()), nullSafe(asset.description()), nullSafe(asset.tags()), asset.type()));
            documents.add(doc);
        }
        Map<String, Object> response = aiService.semanticSearch(request.query(), documents);
        Dtos.AiResultDto recorded = aiService.record(Enums.AnalysisType.SEMANTIC_SEARCH, projectId,
                "search:" + request.query(), response);
        List<Dtos.SemanticMatch> matches = new ArrayList<>();
        Object rawMatches = response.get("matches");
        if (rawMatches instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Map<?, ?> map) {
                    Long id = toLong(map.get("id"));
                    double score = toDouble(map.get("score"));
                    Dtos.AssetDto asset = id == null ? null : byId.get(id);
                    matches.add(new Dtos.SemanticMatch(id,
                            asset == null ? null : asset.name(),
                            asset == null ? null : asset.type(), score));
                }
            }
        }
        return new Dtos.SemanticSearchResponse(request.query(), matches, recorded.modelName(),
                recorded.modelVersion(), recorded.confidence(), "tfidf-embedding");
    }

    @PostMapping("/projects/{projectId}/ai/classify-bug")
    public Dtos.AiResultDto classifyBug(@PathVariable Long projectId,
                                        @Valid @RequestBody Dtos.BugClassifyRequest request) {
        requireProject(projectId);
        Dtos.AiResultDto result = aiService.classifyBug(projectId, request.title(), request.description());
        if (request.bugId() != null) {
            Object category = result.output().get("category");
            testingService.applyBugAi(projectId, request.bugId(),
                    category == null ? null : String.valueOf(category), result.confidence());
        }
        return result;
    }

    @PostMapping("/projects/{projectId}/ai/analyze-crash")
    public Dtos.AiResultDto analyzeCrash(@PathVariable Long projectId,
                                         @Valid @RequestBody Dtos.CrashAnalyzeRequest request) {
        requireProject(projectId);
        Dtos.AiResultDto result = aiService.analyzeCrash(projectId, request.stackTrace(), request.platform());
        if (request.crashId() != null) {
            Object summary = result.output().get("summary");
            Object likelyCause = result.output().get("likely_cause");
            String stored = summary == null ? String.valueOf(likelyCause)
                    : summary + (likelyCause == null ? "" : " Likely cause: " + likelyCause);
            testingService.applyCrashAi(projectId, request.crashId(), stored, result.confidence());
        }
        return result;
    }

    @PostMapping("/projects/{projectId}/ai/narrative-check")
    public Dtos.AiResultDto narrativeCheck(@PathVariable Long projectId,
                                           @Valid @RequestBody Dtos.NarrativeCheckRequest request) {
        requireProject(projectId);
        return aiService.narrativeCheck(projectId, request.text(), request.loreContext());
    }

    @PostMapping("/projects/{projectId}/ai/narrative-draft")
    public Dtos.GeneratedNarrativeDto narrativeDraft(@PathVariable Long projectId,
                                                     @Valid @RequestBody Dtos.AiGenerateRequest request) {
        requireProject(projectId);
        String characterSummary = "";
        if (request.characterId() != null) {
            characterSummary = designService.listCharacters(projectId).stream()
                    .filter(c -> c.id().equals(request.characterId()))
                    .map(c -> c.name() + " (" + nullSafe(c.role()) + "): " + nullSafe(c.personality())
                            + " " + nullSafe(c.biography()))
                    .findFirst().orElse("");
        }
        String lore = buildLoreContext(projectId, request.loreContext());
        Dtos.AiResultDto result = aiService.generateNarrative(projectId, request.kind().name(),
                request.title(), request.prompt(), lore, characterSummary);
        Object draft = result.output().get("draft");
        if (draft == null || String.valueOf(draft).isBlank()) {
            throw ApiException.badRequest("AI service returned no narrative draft; nothing was saved");
        }
        var record = designService.saveAiNarrative(projectId, request.characterId(), request.kind(),
                request.title(), String.valueOf(draft), result.analysisId(), currentUserService.username());
        return new Dtos.GeneratedNarrativeDto(designService.toNarrativeDto(record), result);
    }

    @PostMapping("/projects/{projectId}/ai/release-risk")
    public Dtos.AiResultDto releaseRisk(@PathVariable Long projectId,
                                        @Valid @RequestBody Dtos.ReleaseRiskRequest request) {
        requireProject(projectId);
        Map<String, Object> readiness = testingService.readiness(projectId);
        Map<String, Object> context = new LinkedHashMap<>();
        context.put("project_id", projectId);
        context.put("pass_rate", readiness.get("passRate"));
        context.put("executions", readiness.get("executions"));
        context.put("failed_executions", readiness.get("failed"));
        context.put("open_bugs", readiness.get("openBugs"));
        context.put("critical_open_bugs", readiness.get("criticalOpenBugs"));
        context.put("recent_crashes", readiness.get("recentCrashes7d"));
        context.put("builds", releaseService.listBuilds(projectId).stream().limit(5)
                .map(b -> Map.of("version", b.version(), "status", b.status(), "channel", b.channel())).toList());
        context.put("releases", releaseService.listReleases(projectId).stream().limit(5)
                .map(r -> Map.of("version", r.version(), "status", r.status(), "channel", r.channel())).toList());
        Dtos.TelemetrySummary telemetry = multiplayerService.summary(projectId);
        context.put("telemetry_samples", telemetry.samples());
        context.put("telemetry_synthetic", telemetry.synthetic());
        context.put("notes", request.notes());
        return aiService.releaseRisk(projectId, context);
    }

    @PostMapping("/projects/{projectId}/ai/assistant")
    public Dtos.AssistantResponse assistant(@PathVariable Long projectId,
                                            @Valid @RequestBody Dtos.AssistantRequest request) {
        Dtos.ProjectDetailDto project = projectService.detail(projectId);
        List<Map<String, Object>> context = new ArrayList<>();
        designService.listDocuments(projectId, null).stream().limit(10).forEach(doc -> {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("title", doc.title());
            entry.put("type", doc.type());
            entry.put("text", truncate(nullSafe(doc.summary()) + "\n" + nullSafe(doc.content()), 2500));
            context.add(entry);
        });
        designService.listWorlds(projectId).stream().limit(3).forEach(world -> {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("title", "World: " + world.name());
            entry.put("type", "WORLD");
            entry.put("text", truncate(nullSafe(world.description()) + "\n" + nullSafe(world.lore()), 1800));
            context.add(entry);
        });
        designService.listCharacters(projectId).stream().limit(6).forEach(character -> {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("title", "Character: " + character.name());
            entry.put("type", "CHARACTER");
            entry.put("text", truncate(nullSafe(character.role()) + "\n" + nullSafe(character.biography()), 1200));
            context.add(entry);
        });
        Dtos.AiResultDto result = aiService.assistant(projectId, project.project().name(), request.message(), context);
        Object answer = result.output().get("answer");
        List<String> suggestions = new ArrayList<>();
        if (result.output().get("suggestions") instanceof List<?> list) {
            list.forEach(item -> suggestions.add(String.valueOf(item)));
        }
        List<Map<String, Object>> citations = new ArrayList<>();
        if (result.output().get("citations") instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Map<?, ?> map) {
                    Map<String, Object> citation = new LinkedHashMap<>();
                    map.forEach((key, value) -> citation.put(String.valueOf(key), value));
                    citations.add(citation);
                }
            }
        }
        return new Dtos.AssistantResponse(answer == null ? "No answer returned by the AI service." : String.valueOf(answer),
                suggestions, citations, result.modelName(), result.modelVersion(), result.confidence(),
                result.analysisId());
    }

    private Dtos.ProjectDto requireProject(Long projectId) {
        return projectService.detail(projectId).project();
    }

    private String buildLoreContext(Long projectId, String extra) {
        StringBuilder builder = new StringBuilder();
        if (extra != null) {
            builder.append(extra).append("\n\n");
        }
        designService.listWorlds(projectId).forEach(world -> builder.append("World ")
                .append(world.name()).append(": ").append(nullSafe(world.lore())).append("\n"));
        designService.listDocuments(projectId, null).stream().limit(5).forEach(doc -> builder.append("Doc ")
                .append(doc.title()).append(": ").append(nullSafe(doc.summary())).append("\n"));
        String text = builder.toString();
        return text.length() > 8000 ? text.substring(0, 8000) : text;
    }

    private String nullSafe(String value) {
        return value == null ? "" : value;
    }

    private String truncate(String value, int max) {
        return value == null || value.length() <= max ? value : value.substring(0, max);
    }

    private Long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return value == null ? null : Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private double toDouble(Object value) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        try {
            return value == null ? 0 : Double.parseDouble(String.valueOf(value));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
