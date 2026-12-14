package com.gameverse.studio.web;

import com.gameverse.studio.service.DesignService;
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

@RestController
@RequestMapping("/api/projects/{projectId}")
public class DesignController {

    private final DesignService designService;

    public DesignController(DesignService designService) {
        this.designService = designService;
    }

    @GetMapping("/documents")
    public List<Dtos.DocumentDto> documents(@PathVariable Long projectId,
                                            @RequestParam(required = false) String q) {
        return designService.listDocuments(projectId, q);
    }

    @PostMapping("/documents")
    public Dtos.DocumentDto createDocument(@PathVariable Long projectId,
                                           @Valid @RequestBody Dtos.DocumentRequest request) {
        return designService.createDocument(projectId, request);
    }

    @GetMapping("/documents/{documentId}")
    public Dtos.DocumentDto document(@PathVariable Long projectId, @PathVariable Long documentId) {
        return designService.getDocument(projectId, documentId);
    }

    @PutMapping("/documents/{documentId}")
    public Dtos.DocumentDto updateDocument(@PathVariable Long projectId, @PathVariable Long documentId,
                                           @Valid @RequestBody Dtos.DocumentRequest request) {
        return designService.updateDocument(projectId, documentId, request);
    }

    @DeleteMapping("/documents/{documentId}")
    public Dtos.MessageResponse deleteDocument(@PathVariable Long projectId, @PathVariable Long documentId) {
        designService.deleteDocument(projectId, documentId);
        return new Dtos.MessageResponse("Document deleted");
    }

    @GetMapping("/documents/{documentId}/revisions")
    public List<Dtos.DocumentRevisionDto> revisions(@PathVariable Long projectId,
                                                    @PathVariable Long documentId) {
        return designService.documentRevisions(projectId, documentId);
    }

    @GetMapping("/characters")
    public List<Dtos.CharacterDto> characters(@PathVariable Long projectId) {
        return designService.listCharacters(projectId);
    }

    @PostMapping("/characters")
    public Dtos.CharacterDto createCharacter(@PathVariable Long projectId,
                                             @Valid @RequestBody Dtos.CharacterRequest request) {
        return designService.createCharacter(projectId, request);
    }

    @PutMapping("/characters/{characterId}")
    public Dtos.CharacterDto updateCharacter(@PathVariable Long projectId, @PathVariable Long characterId,
                                             @Valid @RequestBody Dtos.CharacterRequest request) {
        return designService.updateCharacter(projectId, characterId, request);
    }

    @GetMapping("/worlds")
    public List<Dtos.WorldDto> worlds(@PathVariable Long projectId) {
        return designService.listWorlds(projectId);
    }

    @PostMapping("/worlds")
    public Dtos.WorldDto createWorld(@PathVariable Long projectId,
                                     @Valid @RequestBody Dtos.WorldRequest request) {
        return designService.createWorld(projectId, request);
    }

    @PutMapping("/worlds/{worldId}")
    public Dtos.WorldDto updateWorld(@PathVariable Long projectId, @PathVariable Long worldId,
                                     @Valid @RequestBody Dtos.WorldRequest request) {
        return designService.updateWorld(projectId, worldId, request);
    }

    @GetMapping("/quests")
    public List<Dtos.QuestDto> quests(@PathVariable Long projectId) {
        return designService.listQuests(projectId);
    }

    @PostMapping("/quests")
    public Dtos.QuestDto createQuest(@PathVariable Long projectId,
                                     @Valid @RequestBody Dtos.QuestRequest request) {
        return designService.createQuest(projectId, request);
    }

    @PutMapping("/quests/{questId}")
    public Dtos.QuestDto updateQuest(@PathVariable Long projectId, @PathVariable Long questId,
                                     @Valid @RequestBody Dtos.QuestRequest request) {
        return designService.updateQuest(projectId, questId, request);
    }

    @GetMapping("/narrative")
    public List<Dtos.NarrativeDto> narrative(@PathVariable Long projectId,
                                             @RequestParam(required = false) String q) {
        return designService.listNarrative(projectId, q);
    }

    @PostMapping("/narrative")
    public Dtos.NarrativeDto createNarrative(@PathVariable Long projectId,
                                             @Valid @RequestBody Dtos.NarrativeRequest request) {
        return designService.createNarrative(projectId, request);
    }

    @PutMapping("/narrative/{narrativeId}")
    public Dtos.NarrativeDto updateNarrative(@PathVariable Long projectId, @PathVariable Long narrativeId,
                                             @Valid @RequestBody Dtos.NarrativeRequest request) {
        return designService.updateNarrative(projectId, narrativeId, request);
    }

    @PostMapping("/narrative/{narrativeId}/review")
    public Dtos.NarrativeDto reviewNarrative(@PathVariable Long projectId, @PathVariable Long narrativeId,
                                             @Valid @RequestBody Dtos.ReviewRequest request) {
        return designService.reviewNarrative(projectId, narrativeId, request);
    }
}
