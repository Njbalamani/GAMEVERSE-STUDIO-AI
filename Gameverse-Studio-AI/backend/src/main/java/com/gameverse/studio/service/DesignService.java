package com.gameverse.studio.service;

import com.gameverse.studio.domain.DocumentRevision;
import com.gameverse.studio.domain.Enums;
import com.gameverse.studio.domain.GameCharacter;
import com.gameverse.studio.domain.GameDocument;
import com.gameverse.studio.domain.GameLevel;
import com.gameverse.studio.domain.GameProject;
import com.gameverse.studio.domain.GameWorld;
import com.gameverse.studio.domain.NarrativeRecord;
import com.gameverse.studio.domain.Quest;
import com.gameverse.studio.domain.User;
import com.gameverse.studio.repository.DocumentRevisionRepository;
import com.gameverse.studio.repository.GameCharacterRepository;
import com.gameverse.studio.repository.GameDocumentRepository;
import com.gameverse.studio.repository.GameLevelRepository;
import com.gameverse.studio.repository.GameWorldRepository;
import com.gameverse.studio.repository.NarrativeRecordRepository;
import com.gameverse.studio.repository.QuestRepository;
import com.gameverse.studio.security.CurrentUserService;
import com.gameverse.studio.web.ApiException;
import com.gameverse.studio.web.dto.Dtos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DesignService {

    private final GameDocumentRepository documentRepository;
    private final DocumentRevisionRepository revisionRepository;
    private final GameCharacterRepository characterRepository;
    private final GameWorldRepository worldRepository;
    private final QuestRepository questRepository;
    private final NarrativeRecordRepository narrativeRepository;
    private final GameLevelRepository levelRepository;
    private final ProjectService projectService;
    private final ProjectAccessService accessService;
    private final CurrentUserService currentUserService;
    private final AuditService auditService;
    private final ActivityPublisher activityPublisher;

    public DesignService(GameDocumentRepository documentRepository,
                         DocumentRevisionRepository revisionRepository,
                         GameCharacterRepository characterRepository,
                         GameWorldRepository worldRepository,
                         QuestRepository questRepository,
                         NarrativeRecordRepository narrativeRepository,
                         GameLevelRepository levelRepository,
                         ProjectService projectService,
                         ProjectAccessService accessService,
                         CurrentUserService currentUserService,
                         AuditService auditService,
                         ActivityPublisher activityPublisher) {
        this.documentRepository = documentRepository;
        this.revisionRepository = revisionRepository;
        this.characterRepository = characterRepository;
        this.worldRepository = worldRepository;
        this.questRepository = questRepository;
        this.narrativeRepository = narrativeRepository;
        this.levelRepository = levelRepository;
        this.projectService = projectService;
        this.accessService = accessService;
        this.currentUserService = currentUserService;
        this.auditService = auditService;
        this.activityPublisher = activityPublisher;
    }

    public GameProject requireProject(Long projectId) {
        return projectService.requireProject(projectId);
    }

    public User requireUser() {
        return currentUserService.require();
    }

    // -------------------- Documents --------------------

    @Transactional(readOnly = true)
    public List<Dtos.DocumentDto> listDocuments(Long projectId, String q) {
        GameProject project = requireProject(projectId);
        accessService.requireRead(project, requireUser());
        List<GameDocument> docs = (q == null || q.isBlank())
                ? documentRepository.findByProjectIdOrderByUpdatedAtDesc(projectId)
                : documentRepository.search(projectId, q.trim());
        return docs.stream().map(this::toDocumentDto).toList();
    }

    @Transactional(readOnly = true)
    public Dtos.DocumentDto getDocument(Long projectId, Long documentId) {
        GameProject project = requireProject(projectId);
        accessService.requireRead(project, requireUser());
        return toDocumentDto(findDocument(projectId, documentId));
    }

    @Transactional
    public Dtos.DocumentDto createDocument(Long projectId, Dtos.DocumentRequest request) {
        GameProject project = requireProject(projectId);
        User user = requireUser();
        accessService.requireContributor(project, user);
        GameDocument document = new GameDocument();
        document.setProject(project);
        document.setType(request.type());
        document.setTitle(request.title().trim());
        document.setContent(request.content());
        document.setSummary(request.summary());
        document.setRevision(1);
        document.setCreatedBy(user);
        document = documentRepository.save(document);
        snapshot(document, user.getUsername());
        auditService.log("DOCUMENT_CREATED", "GameDocument", document.getId(), projectId, document.getTitle());
        activityPublisher.project(projectId, "DOCUMENT_CREATED", "GameDocument", document.getId());
        return toDocumentDto(document);
    }

    @Transactional
    public Dtos.DocumentDto updateDocument(Long projectId, Long documentId, Dtos.DocumentRequest request) {
        GameProject project = requireProject(projectId);
        User user = requireUser();
        accessService.requireContributor(project, user);
        GameDocument document = findDocument(projectId, documentId);
        document.setType(request.type());
        document.setTitle(request.title().trim());
        document.setContent(request.content());
        if (request.summary() != null && !request.summary().isBlank()) {
            document.setSummary(request.summary());
        }
        document.setRevision(document.getRevision() + 1);
        document = documentRepository.save(document);
        snapshot(document, user.getUsername());
        auditService.log("DOCUMENT_UPDATED", "GameDocument", document.getId(), projectId,
                "Revision " + document.getRevision());
        activityPublisher.project(projectId, "DOCUMENT_UPDATED", "GameDocument", document.getId());
        return toDocumentDto(document);
    }

    @Transactional
    public void deleteDocument(Long projectId, Long documentId) {
        GameProject project = requireProject(projectId);
        accessService.requireContributor(project, requireUser());
        GameDocument document = findDocument(projectId, documentId);
        revisionRepository.deleteAll(revisionRepository.findByDocumentIdOrderByRevisionDesc(documentId));
        documentRepository.delete(document);
        auditService.log("DOCUMENT_DELETED", "GameDocument", documentId, projectId, document.getTitle());
        activityPublisher.project(projectId, "DOCUMENT_DELETED", "GameDocument", documentId);
    }

    @Transactional(readOnly = true)
    public List<Dtos.DocumentRevisionDto> documentRevisions(Long projectId, Long documentId) {
        GameProject project = requireProject(projectId);
        accessService.requireRead(project, requireUser());
        findDocument(projectId, documentId);
        return revisionRepository.findByDocumentIdOrderByRevisionDesc(documentId).stream()
                .map(r -> new Dtos.DocumentRevisionDto(r.getId(), documentId, r.getRevision(), r.getTitle(),
                        r.getContent(), r.getSummary(), r.getEditedBy(), r.getCreatedAt()))
                .toList();
    }

    @Transactional
    public void applyDocumentSummary(Long projectId, Long documentId, String summary, String actor) {
        GameDocument document = findDocument(projectId, documentId);
        document.setSummary(summary);
        documentRepository.save(document);
        auditService.logAs(actor, "DOCUMENT_SUMMARIZED", "GameDocument", documentId, projectId,
                "AI summary stored");
    }

    private void snapshot(GameDocument document, String editor) {
        DocumentRevision revision = new DocumentRevision();
        revision.setDocument(document);
        revision.setRevision(document.getRevision());
        revision.setTitle(document.getTitle());
        revision.setContent(document.getContent());
        revision.setSummary(document.getSummary());
        revision.setEditedBy(editor);
        revisionRepository.save(revision);
    }

    private GameDocument findDocument(Long projectId, Long documentId) {
        return documentRepository.findByIdAndProjectId(documentId, projectId)
                .orElseThrow(() -> ApiException.notFound("Document not found"));
    }

    // -------------------- Characters --------------------

    @Transactional(readOnly = true)
    public List<Dtos.CharacterDto> listCharacters(Long projectId) {
        GameProject project = requireProject(projectId);
        accessService.requireRead(project, requireUser());
        return characterRepository.findByProjectIdOrderByNameAsc(projectId).stream()
                .map(this::toCharacterDto).toList();
    }

    @Transactional
    public Dtos.CharacterDto createCharacter(Long projectId, Dtos.CharacterRequest request) {
        GameProject project = requireProject(projectId);
        accessService.requireContributor(project, requireUser());
        GameCharacter character = new GameCharacter();
        character.setProject(project);
        applyCharacter(character, request);
        character = characterRepository.save(character);
        auditService.log("CHARACTER_CREATED", "GameCharacter", character.getId(), projectId, character.getName());
        activityPublisher.project(projectId, "CHARACTER_CREATED", "GameCharacter", character.getId());
        return toCharacterDto(character);
    }

    @Transactional
    public Dtos.CharacterDto updateCharacter(Long projectId, Long characterId, Dtos.CharacterRequest request) {
        GameProject project = requireProject(projectId);
        accessService.requireContributor(project, requireUser());
        GameCharacter character = characterRepository.findByIdAndProjectId(characterId, projectId)
                .orElseThrow(() -> ApiException.notFound("Character not found"));
        applyCharacter(character, request);
        character = characterRepository.save(character);
        auditService.log("CHARACTER_UPDATED", "GameCharacter", character.getId(), projectId, character.getName());
        activityPublisher.project(projectId, "CHARACTER_UPDATED", "GameCharacter", character.getId());
        return toCharacterDto(character);
    }

    private void applyCharacter(GameCharacter character, Dtos.CharacterRequest request) {
        character.setName(request.name().trim());
        character.setRole(request.role());
        character.setArchetype(request.archetype());
        character.setBiography(request.biography());
        character.setAppearance(request.appearance());
        character.setPersonality(request.personality());
        character.setDialogueStyle(request.dialogueStyle());
        character.setTags(request.tags());
        character.setAffinity(request.affinity() == null ? 50 : Math.max(0, Math.min(100, request.affinity())));
        character.setPortraitAssetId(request.portraitAssetId());
        if (request.accentColor() != null && !request.accentColor().isBlank()) {
            character.setAccentColor(request.accentColor());
        }
    }

    private Dtos.CharacterDto toCharacterDto(GameCharacter c) {
        return new Dtos.CharacterDto(c.getId(), c.getProject().getId(), c.getName(), c.getRole(), c.getArchetype(),
                c.getBiography(), c.getAppearance(), c.getPersonality(), c.getDialogueStyle(), c.getTags(),
                c.getAffinity(), c.getPortraitAssetId(), c.getAccentColor(), c.getCreatedAt(), c.getUpdatedAt());
    }

    // -------------------- Worlds --------------------

    @Transactional(readOnly = true)
    public List<Dtos.WorldDto> listWorlds(Long projectId) {
        GameProject project = requireProject(projectId);
        accessService.requireRead(project, requireUser());
        return worldRepository.findByProjectIdOrderByUpdatedAtDesc(projectId).stream()
                .map(this::toWorldDto).toList();
    }

    @Transactional
    public Dtos.WorldDto createWorld(Long projectId, Dtos.WorldRequest request) {
        GameProject project = requireProject(projectId);
        accessService.requireContributor(project, requireUser());
        GameWorld world = new GameWorld();
        world.setProject(project);
        applyWorld(world, request);
        world = worldRepository.save(world);
        auditService.log("WORLD_CREATED", "GameWorld", world.getId(), projectId, world.getName());
        activityPublisher.project(projectId, "WORLD_CREATED", "GameWorld", world.getId());
        return toWorldDto(world);
    }

    @Transactional
    public Dtos.WorldDto updateWorld(Long projectId, Long worldId, Dtos.WorldRequest request) {
        GameProject project = requireProject(projectId);
        accessService.requireContributor(project, requireUser());
        GameWorld world = worldRepository.findByIdAndProjectId(worldId, projectId)
                .orElseThrow(() -> ApiException.notFound("World not found"));
        applyWorld(world, request);
        world = worldRepository.save(world);
        auditService.log("WORLD_UPDATED", "GameWorld", world.getId(), projectId, world.getName());
        activityPublisher.project(projectId, "WORLD_UPDATED", "GameWorld", world.getId());
        return toWorldDto(world);
    }

    private void applyWorld(GameWorld world, Dtos.WorldRequest request) {
        world.setName(request.name().trim());
        world.setBiome(request.biome());
        world.setDescription(request.description());
        world.setLore(request.lore());
        world.setGravity(request.gravity() == null ? 9.81 : request.gravity());
        world.setDaylightCycle(request.daylightCycle() == null ? Boolean.TRUE : request.daylightCycle());
        if (request.sceneJson() != null) {
            world.setSceneJson(request.sceneJson());
        }
        if (request.thumbnailColor() != null && !request.thumbnailColor().isBlank()) {
            world.setThumbnailColor(request.thumbnailColor());
        }
    }

    public GameWorld requireWorld(Long projectId, Long worldId) {
        return worldRepository.findByIdAndProjectId(worldId, projectId)
                .orElseThrow(() -> ApiException.notFound("World not found"));
    }

    public Dtos.WorldDto toWorldDto(GameWorld w) {
        return new Dtos.WorldDto(w.getId(), w.getProject().getId(), w.getName(), w.getBiome(), w.getDescription(),
                w.getLore(), w.getGravity(), w.getDaylightCycle(), w.getSceneJson(), w.getThumbnailColor(),
                w.getCurrentSceneVersion(), w.getCreatedAt(), w.getUpdatedAt());
    }

    // -------------------- Quests --------------------

    @Transactional(readOnly = true)
    public List<Dtos.QuestDto> listQuests(Long projectId) {
        GameProject project = requireProject(projectId);
        accessService.requireRead(project, requireUser());
        return questRepository.findByProjectIdOrderByUpdatedAtDesc(projectId).stream().map(this::toQuestDto).toList();
    }

    @Transactional
    public Dtos.QuestDto createQuest(Long projectId, Dtos.QuestRequest request) {
        GameProject project = requireProject(projectId);
        accessService.requireContributor(project, requireUser());
        Quest quest = new Quest();
        quest.setProject(project);
        applyQuest(quest, projectId, request);
        quest = questRepository.save(quest);
        auditService.log("QUEST_CREATED", "Quest", quest.getId(), projectId, quest.getTitle());
        activityPublisher.project(projectId, "QUEST_CREATED", "Quest", quest.getId());
        return toQuestDto(quest);
    }

    @Transactional
    public Dtos.QuestDto updateQuest(Long projectId, Long questId, Dtos.QuestRequest request) {
        GameProject project = requireProject(projectId);
        accessService.requireContributor(project, requireUser());
        Quest quest = questRepository.findByIdAndProjectId(questId, projectId)
                .orElseThrow(() -> ApiException.notFound("Quest not found"));
        applyQuest(quest, projectId, request);
        quest = questRepository.save(quest);
        auditService.log("QUEST_UPDATED", "Quest", quest.getId(), projectId, quest.getTitle());
        activityPublisher.project(projectId, "QUEST_UPDATED", "Quest", quest.getId());
        return toQuestDto(quest);
    }

    private void applyQuest(Quest quest, Long projectId, Dtos.QuestRequest request) {
        quest.setTitle(request.title().trim());
        quest.setDescription(request.description());
        quest.setObjectivesJson(request.objectivesJson());
        quest.setRewards(request.rewards());
        quest.setStatus(request.status() == null ? Enums.QuestStatus.DRAFT : request.status());
        quest.setNarrativeRecordId(request.narrativeRecordId());
        if (request.levelId() != null) {
            GameLevel level = levelRepository.findByIdAndProjectId(request.levelId(), projectId)
                    .orElseThrow(() -> ApiException.badRequest("Level does not belong to this project"));
            quest.setLevel(level);
        } else {
            quest.setLevel(null);
        }
    }

    private Dtos.QuestDto toQuestDto(Quest q) {
        return new Dtos.QuestDto(q.getId(), q.getProject().getId(),
                q.getLevel() == null ? null : q.getLevel().getId(),
                q.getLevel() == null ? null : q.getLevel().getName(),
                q.getTitle(), q.getDescription(), q.getObjectivesJson(), q.getRewards(), q.getStatus().name(),
                q.getNarrativeRecordId(), q.getCreatedAt(), q.getUpdatedAt());
    }

    // -------------------- Narrative --------------------

    @Transactional(readOnly = true)
    public List<Dtos.NarrativeDto> listNarrative(Long projectId, String q) {
        GameProject project = requireProject(projectId);
        accessService.requireRead(project, requireUser());
        List<NarrativeRecord> records = (q == null || q.isBlank())
                ? narrativeRepository.findByProjectIdOrderByUpdatedAtDesc(projectId)
                : narrativeRepository.search(projectId, q.trim());
        return records.stream().map(this::toNarrativeDto).toList();
    }

    @Transactional
    public Dtos.NarrativeDto createNarrative(Long projectId, Dtos.NarrativeRequest request) {
        GameProject project = requireProject(projectId);
        User user = requireUser();
        accessService.requireContributor(project, user);
        NarrativeRecord record = new NarrativeRecord();
        record.setProject(project);
        applyNarrative(record, projectId, request);
        record.setCreatedBy(user.getUsername());
        record = narrativeRepository.save(record);
        auditService.log("NARRATIVE_CREATED", "NarrativeRecord", record.getId(), projectId, record.getTitle());
        activityPublisher.project(projectId, "NARRATIVE_CREATED", "NarrativeRecord", record.getId());
        return toNarrativeDto(record);
    }

    @Transactional
    public Dtos.NarrativeDto updateNarrative(Long projectId, Long narrativeId, Dtos.NarrativeRequest request) {
        GameProject project = requireProject(projectId);
        accessService.requireContributor(project, requireUser());
        NarrativeRecord record = requireNarrative(projectId, narrativeId);
        applyNarrative(record, projectId, request);
        record = narrativeRepository.save(record);
        auditService.log("NARRATIVE_UPDATED", "NarrativeRecord", record.getId(), projectId, record.getTitle());
        activityPublisher.project(projectId, "NARRATIVE_UPDATED", "NarrativeRecord", record.getId());
        return toNarrativeDto(record);
    }

    @Transactional
    public Dtos.NarrativeDto reviewNarrative(Long projectId, Long narrativeId, Dtos.ReviewRequest request) {
        GameProject project = requireProject(projectId);
        accessService.requireContributor(project, requireUser());
        NarrativeRecord record = requireNarrative(projectId, narrativeId);
        record.setStatus(request.status());
        record.setReviewerNotes(request.reviewerNotes());
        record = narrativeRepository.save(record);
        auditService.log("NARRATIVE_REVIEWED", "NarrativeRecord", record.getId(), projectId,
                "Status set to " + request.status());
        activityPublisher.project(projectId, "NARRATIVE_REVIEWED", "NarrativeRecord", record.getId());
        return toNarrativeDto(record);
    }

    @Transactional
    public NarrativeRecord saveAiNarrative(Long projectId, Long characterId, Enums.NarrativeKind kind,
                                            String title, String content, Long analysisId, String actor) {
        GameProject project = requireProject(projectId);
        NarrativeRecord record = new NarrativeRecord();
        record.setProject(project);
        record.setKind(kind);
        record.setTitle(title);
        record.setContent(content);
        record.setStatus(Enums.NarrativeStatus.AI_GENERATED);
        record.setAiAnalysisId(analysisId);
        record.setCreatedBy(actor);
        if (characterId != null) {
            GameCharacter character = characterRepository.findByIdAndProjectId(characterId, projectId)
                    .orElseThrow(() -> ApiException.badRequest("Character does not belong to this project"));
            record.setCharacter(character);
        }
        record = narrativeRepository.save(record);
        auditService.logAs(actor, "NARRATIVE_AI_DRAFTED", "NarrativeRecord", record.getId(), projectId,
                "AI-generated draft awaiting human review");
        activityPublisher.project(projectId, "NARRATIVE_AI_DRAFTED", "NarrativeRecord", record.getId());
        return record;
    }

    public NarrativeRecord requireNarrative(Long projectId, Long narrativeId) {
        return narrativeRepository.findByIdAndProjectId(narrativeId, projectId)
                .orElseThrow(() -> ApiException.notFound("Narrative record not found"));
    }

    private void applyNarrative(NarrativeRecord record, Long projectId, Dtos.NarrativeRequest request) {
        record.setKind(request.kind());
        record.setTitle(request.title().trim());
        record.setContent(request.content());
        if (request.status() != null) {
            record.setStatus(request.status());
        }
        if (request.characterId() != null) {
            GameCharacter character = characterRepository.findByIdAndProjectId(request.characterId(), projectId)
                    .orElseThrow(() -> ApiException.badRequest("Character does not belong to this project"));
            record.setCharacter(character);
        } else {
            record.setCharacter(null);
        }
    }

    public Dtos.NarrativeDto toNarrativeDto(NarrativeRecord n) {
        return new Dtos.NarrativeDto(n.getId(), n.getProject().getId(),
                n.getCharacter() == null ? null : n.getCharacter().getId(),
                n.getCharacter() == null ? null : n.getCharacter().getName(),
                n.getKind().name(), n.getTitle(), n.getContent(), n.getStatus().name(), n.getAiAnalysisId(),
                n.getReviewerNotes(), n.getCreatedBy(), n.getCreatedAt(), n.getUpdatedAt());
    }

    public Dtos.DocumentDto toDocumentDto(GameDocument d) {
        return new Dtos.DocumentDto(d.getId(), d.getProject().getId(), d.getType().name(), d.getTitle(),
                d.getContent(), d.getSummary(), d.getRevision(),
                d.getCreatedBy() == null ? null : d.getCreatedBy().getUsername(),
                d.getCreatedAt(), d.getUpdatedAt());
    }
}
