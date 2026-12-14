package com.gameverse.studio.web;

import com.gameverse.studio.config.AppProperties;
import com.gameverse.studio.service.ReleaseService;
import com.gameverse.studio.web.dto.Dtos;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@RestController
@RequestMapping("/api/webhooks")
public class WebhookController {

    private final ReleaseService releaseService;
    private final AppProperties properties;

    public WebhookController(ReleaseService releaseService, AppProperties properties) {
        this.releaseService = releaseService;
        this.properties = properties;
    }

    @PostMapping("/builds")
    public Dtos.BuildDto buildWebhook(@RequestHeader(value = "X-Build-Secret", required = false) String secret,
                                      @Valid @RequestBody Dtos.BuildWebhookRequest request) {
        String expected = properties.getBuildAdapter().getWebhookSecret();
        if (secret == null || expected == null || !MessageDigest.isEqual(
                secret.getBytes(StandardCharsets.UTF_8), expected.getBytes(StandardCharsets.UTF_8))) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid build adapter secret");
        }
        return releaseService.ingestBuildWebhook(request.projectId(), request);
    }
}
