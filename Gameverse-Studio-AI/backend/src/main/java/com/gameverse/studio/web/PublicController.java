package com.gameverse.studio.web;

import com.gameverse.studio.config.AppProperties;
import com.gameverse.studio.service.AiService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/public")
public class PublicController {

    private final AiService aiService;
    private final AppProperties properties;

    public PublicController(AiService aiService, AppProperties properties) {
        this.aiService = aiService;
        this.properties = properties;
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("service", "gameverse-studio-api");
        result.put("version", "1.0.0");
        result.put("time", Instant.now().toString());
        result.put("buildAdapter", properties.getBuildAdapter().getProvider());
        result.put("ai", aiService.health());
        return result;
    }
}
