package com.gameverse.studio.web;

import com.gameverse.studio.service.MultiplayerService;
import com.gameverse.studio.web.dto.Dtos;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/projects/{projectId}/multiplayer")
public class MultiplayerController {

    private final MultiplayerService multiplayerService;

    public MultiplayerController(MultiplayerService multiplayerService) {
        this.multiplayerService = multiplayerService;
    }

    @GetMapping("/summary")
    public Dtos.TelemetrySummary summary(@PathVariable Long projectId) {
        return multiplayerService.summary(projectId);
    }

    @PostMapping("/metrics")
    public Dtos.MetricDto ingest(@PathVariable Long projectId,
                                 @Valid @RequestBody Dtos.MetricRequest request) {
        return multiplayerService.ingest(projectId, request);
    }

    @PostMapping("/simulate")
    public Dtos.TelemetrySummary simulate(@PathVariable Long projectId,
                                          @RequestParam(defaultValue = "24") int count) {
        return multiplayerService.simulate(projectId, count);
    }
}
