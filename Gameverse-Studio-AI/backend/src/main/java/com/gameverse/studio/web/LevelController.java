package com.gameverse.studio.web;

import com.gameverse.studio.service.LevelService;
import com.gameverse.studio.web.dto.Dtos;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/projects/{projectId}/levels")
public class LevelController {

    private final LevelService levelService;

    public LevelController(LevelService levelService) {
        this.levelService = levelService;
    }

    @GetMapping
    public List<Dtos.LevelDto> list(@PathVariable Long projectId) {
        return levelService.list(projectId);
    }

    @PostMapping
    public Dtos.LevelDto create(@PathVariable Long projectId, @Valid @RequestBody Dtos.LevelRequest request) {
        return levelService.create(projectId, request);
    }

    @PutMapping("/{levelId}")
    public Dtos.LevelDto update(@PathVariable Long projectId, @PathVariable Long levelId,
                                @Valid @RequestBody Dtos.LevelRequest request) {
        return levelService.update(projectId, levelId, request);
    }

    @PostMapping("/{levelId}/review")
    public Dtos.LevelDto review(@PathVariable Long projectId, @PathVariable Long levelId,
                                @Valid @RequestBody Dtos.ApprovalRequest request) {
        return levelService.review(projectId, levelId, request);
    }

    @GetMapping("/{levelId}/explorer")
    public Map<String, Object> explorer(@PathVariable Long projectId, @PathVariable Long levelId) {
        return levelService.explorer(projectId, levelId);
    }

    @DeleteMapping("/{levelId}")
    public Dtos.MessageResponse delete(@PathVariable Long projectId, @PathVariable Long levelId) {
        levelService.delete(projectId, levelId);
        return new Dtos.MessageResponse("Level deleted");
    }
}
