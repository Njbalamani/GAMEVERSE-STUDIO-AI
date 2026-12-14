package com.gameverse.studio.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gameverse.studio.config.AppProperties;
import com.gameverse.studio.domain.AIAnalysis;
import com.gameverse.studio.domain.Enums;
import com.gameverse.studio.domain.GameProject;
import com.gameverse.studio.repository.AIAnalysisRepository;
import com.gameverse.studio.repository.GameProjectRepository;
import com.gameverse.studio.security.CurrentUserService;
import com.gameverse.studio.web.ApiException;
import com.gameverse.studio.web.dto.Dtos;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AiService {

    private final RestClient restClient;
    private final AIAnalysisRepository analysisRepository;
    private final GameProjectRepository projectRepository;
    private final CurrentUserService currentUserService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public AiService(AppProperties properties, AIAnalysisRepository analysisRepository,
                     GameProjectRepository projectRepository, CurrentUserService currentUserService,
                     AuditService auditService, ObjectMapper objectMapper) {
        this.analysisRepository = analysisRepository;
        this.projectRepository = projectRepository;
        this.currentUserService = currentUserService;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(properties.getAi().getTimeoutSeconds() * 1000);
        this.restClient = RestClient.builder()
                .baseUrl(properties.getAi().getBaseUrl())
                .requestFactory(factory)
                .build();
    }

    public Map<String, Object> health() {
        try {
            Map<String, Object> response = restClient.get().uri("/health").retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {
                    });
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("available", true);
            result.put("detail", response);
            return result;
        } catch (Exception ex) {
            return Map.of("available", false, "detail", Map.of("status", "unavailable"));
        }
    }

    public Map<String, Object> models() {
        return get("/models");
    }

    public Map<String, Object> evaluation() {
        return get("/evaluate");
    }

    public Dtos.AiResultDto summarize(Long projectId, String text) {
        Map<String, Object> response = post("/summarize", Map.of("text", text));
        return record(Enums.AnalysisType.SUMMARIZE, projectId, "summary:" + text.length() + " chars", response);
    }

    public Dtos.AiResultDto classifyAsset(Long projectId, String name, String description, String mimeType, String tags) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("name", name);
        payload.put("description", description);
        payload.put("mime_type", mimeType);
        payload.put("tags", tags);
        return record(Enums.AnalysisType.CLASSIFY_ASSET, projectId, "asset:" + name, post("/classify/asset", payload));
    }

    public Map<String, Object> semanticSearch(String query, List<Map<String, Object>> documents) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("query", query);
        payload.put("documents", documents);
        return post("/search/assets", payload);
    }

    public Dtos.AiResultDto classifyBug(Long projectId, String title, String description) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("title", title);
        payload.put("description", description);
        return record(Enums.AnalysisType.BUG_CLASSIFY, projectId, "bug:" + title, post("/classify/bug", payload));
    }

    public Dtos.AiResultDto analyzeCrash(Long projectId, String stackTrace, String platform) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("stack_trace", stackTrace);
        payload.put("platform", platform);
        return record(Enums.AnalysisType.CRASH_ANALYZE, projectId, "crash:" + stackTrace.length() + " chars",
                post("/analyze/crash", payload));
    }

    public Dtos.AiResultDto narrativeCheck(Long projectId, String text, String loreContext) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("text", text);
        payload.put("lore_context", loreContext);
        return record(Enums.AnalysisType.NARRATIVE_CHECK, projectId, "narrative:" + text.length() + " chars",
                post("/narrative/check", payload));
    }

    public Dtos.AiResultDto generateNarrative(Long projectId, String kind, String title, String prompt,
                                              String loreContext, String character) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("kind", kind);
        payload.put("title", title);
        payload.put("prompt", prompt);
        payload.put("lore_context", loreContext);
        payload.put("character", character);
        return record(Enums.AnalysisType.NARRATIVE_CHECK, projectId, "draft:" + title,
                post("/narrative/generate", payload));
    }

    public Dtos.AiResultDto releaseRisk(Long projectId, Map<String, Object> context) {
        return record(Enums.AnalysisType.RELEASE_RISK, projectId, "release-risk", post("/release/risk", context));
    }

    public Dtos.AiResultDto assistant(Long projectId, String projectName, String message,
                                      List<Map<String, Object>> context) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("message", message);
        payload.put("project_name", projectName);
        payload.put("context", context);
        return record(Enums.AnalysisType.SEMANTIC_SEARCH, projectId, "assistant:" + message,
                post("/assistant", payload));
    }

    public Dtos.AiResultDto record(Enums.AnalysisType type, Long projectId, String inputRef,
                                   Map<String, Object> response) {
        AIAnalysis analysis = new AIAnalysis();
        if (projectId != null) {
            GameProject project = projectRepository.findById(projectId).orElse(null);
            analysis.setProject(project);
        }
        analysis.setAnalysisType(type);
        analysis.setInputRef(inputRef);
        String model = stringValue(response.get("model"), stringValue(response.get("model_name"), "unknown"));
        String version = stringValue(response.get("model_version"), "unknown");
        analysis.setModelName(model);
        analysis.setModelVersion(version);
        Double confidence = numberValue(response.get("confidence"));
        analysis.setConfidence(confidence);
        try {
            analysis.setOutputJson(objectMapper.writeValueAsString(response));
        } catch (Exception e) {
            throw new IllegalStateException("Unable to serialize AI response", e);
        }
        analysis.setCreatedBy(currentUserService.optional().map(u -> u.getUsername()).orElse("ai-service"));
        analysis = analysisRepository.save(analysis);
        auditService.logAs(analysis.getCreatedBy(), "AI_ANALYSIS", "AIAnalysis", analysis.getId(), projectId,
                type + " via " + model + " v" + version);
        return toDto(analysis);
    }

    public Dtos.AiResultDto toDto(AIAnalysis analysis) {
        Map<String, Object> output;
        try {
            output = analysis.getOutputJson() == null ? Map.of()
                    : objectMapper.readValue(analysis.getOutputJson(), new TypeReference<Map<String, Object>>() {
            });
        } catch (Exception e) {
            output = Map.of("raw", String.valueOf(analysis.getOutputJson()));
        }
        return new Dtos.AiResultDto(analysis.getId(), analysis.getAnalysisType().name(), analysis.getModelName(),
                analysis.getModelVersion(), analysis.getConfidence(), output, analysis.getCreatedAt());
    }

    private Map<String, Object> get(String path) {
        try {
            Map<String, Object> response = restClient.get().uri(path).retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {
                    });
            return response == null ? Map.of() : response;
        } catch (RestClientResponseException ex) {
            throw ApiException.badRequest("AI service rejected request: " + safeBody(ex));
        } catch (ResourceAccessException ex) {
            throw ApiException.serviceUnavailable("AI service is not reachable at " + "the configured base URL");
        }
    }

    private Map<String, Object> post(String path, Map<String, Object> payload) {
        try {
            Map<String, Object> response = restClient.post().uri(path)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {
                    });
            return response == null ? new LinkedHashMap<>() : response;
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().is4xxClientError()) {
                throw ApiException.badRequest("AI service rejected request: " + safeBody(ex));
            }
            throw ApiException.serviceUnavailable("AI service failed with status " + ex.getStatusCode().value());
        } catch (ResourceAccessException ex) {
            throw ApiException.serviceUnavailable("AI service is unreachable. Start the FastAPI microservice and retry.");
        }
    }

    private String safeBody(RestClientResponseException ex) {
        String body = ex.getResponseBodyAsString();
        return body == null ? ex.getStatusText() : body.substring(0, Math.min(body.length(), 400));
    }

    private String stringValue(Object value, String fallback) {
        return value == null ? fallback : String.valueOf(value);
    }

    private Double numberValue(Object value) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        if (value instanceof String text) {
            try {
                return Double.parseDouble(text);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    public List<Dtos.AnalysisDto> analyses(Long projectId) {
        List<AIAnalysis> analyses = projectId == null
                ? analysisRepository.findTop50ByOrderByCreatedAtDesc()
                : analysisRepository.findByProjectIdOrderByCreatedAtDesc(projectId);
        return analyses.stream().map(a -> new Dtos.AnalysisDto(a.getId(),
                a.getProject() == null ? null : a.getProject().getId(), a.getAnalysisType().name(),
                a.getModelName(), a.getModelVersion(), a.getConfidence(), a.getOutputJson(),
                a.getCreatedBy(), a.getCreatedAt())).toList();
    }

    public List<String> suggestionsFrom(Map<String, Object> response) {
        List<String> suggestions = new ArrayList<>();
        Object raw = response.get("suggestions");
        if (raw instanceof List<?> list) {
            list.forEach(item -> suggestions.add(String.valueOf(item)));
        }
        return suggestions;
    }
}
