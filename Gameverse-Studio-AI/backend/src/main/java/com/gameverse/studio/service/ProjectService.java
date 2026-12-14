package com.gameverse.studio.service;

import com.gameverse.studio.domain.Enums;
import com.gameverse.studio.domain.GameProject;
import com.gameverse.studio.domain.ProjectMembership;
import com.gameverse.studio.domain.User;
import com.gameverse.studio.repository.BugReportRepository;
import com.gameverse.studio.repository.BuildRecordRepository;
import com.gameverse.studio.repository.GameCharacterRepository;
import com.gameverse.studio.repository.GameDocumentRepository;
import com.gameverse.studio.repository.GameLevelRepository;
import com.gameverse.studio.repository.GameProjectRepository;
import com.gameverse.studio.repository.GameWorldRepository;
import com.gameverse.studio.repository.ProjectMembershipRepository;
import com.gameverse.studio.repository.ReleaseRecordRepository;
import com.gameverse.studio.repository.SceneAssetRepository;
import com.gameverse.studio.repository.UserRepository;
import com.gameverse.studio.security.CurrentUserService;
import com.gameverse.studio.web.ApiException;
import com.gameverse.studio.web.dto.Dtos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class ProjectService {

    private final GameProjectRepository projectRepository;
    private final ProjectMembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final GameDocumentRepository documentRepository;
    private final GameCharacterRepository characterRepository;
    private final GameWorldRepository worldRepository;
    private final GameLevelRepository levelRepository;
    private final SceneAssetRepository assetRepository;
    private final BugReportRepository bugRepository;
    private final BuildRecordRepository buildRepository;
    private final ReleaseRecordRepository releaseRepository;
    private final CurrentUserService currentUserService;
    private final ProjectAccessService accessService;
    private final AuditService auditService;
    private final ActivityPublisher activityPublisher;

    public ProjectService(GameProjectRepository projectRepository,
                          ProjectMembershipRepository membershipRepository,
                          UserRepository userRepository,
                          GameDocumentRepository documentRepository,
                          GameCharacterRepository characterRepository,
                          GameWorldRepository worldRepository,
                          GameLevelRepository levelRepository,
                          SceneAssetRepository assetRepository,
                          BugReportRepository bugRepository,
                          BuildRecordRepository buildRepository,
                          ReleaseRecordRepository releaseRepository,
                          CurrentUserService currentUserService,
                          ProjectAccessService accessService,
                          AuditService auditService,
                          ActivityPublisher activityPublisher) {
        this.projectRepository = projectRepository;
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
        this.documentRepository = documentRepository;
        this.characterRepository = characterRepository;
        this.worldRepository = worldRepository;
        this.levelRepository = levelRepository;
        this.assetRepository = assetRepository;
        this.bugRepository = bugRepository;
        this.buildRepository = buildRepository;
        this.releaseRepository = releaseRepository;
        this.currentUserService = currentUserService;
        this.accessService = accessService;
        this.auditService = auditService;
        this.activityPublisher = activityPublisher;
    }

    @Transactional
    public Dtos.ProjectDto create(Dtos.ProjectRequest request) {
        User user = currentUserService.require();
        String slug = request.slug() == null || request.slug().isBlank()
                ? uniqueSlug(request.name()) : uniqueSlug(request.slug());
        GameProject project = new GameProject();
        project.setName(request.name().trim());
        project.setSlug(slug);
        project.setGenre(request.genre());
        project.setPlatforms(request.platforms());
        project.setSummary(request.summary());
        project.setStatus(request.status() == null ? Enums.ProjectStatus.CONCEPT : request.status());
        project.setAccentColor(request.accentColor() == null ? "#7c5cff" : request.accentColor());
        project.setTargetEngine(request.targetEngine());
        project.setCreatedBy(user);
        project = projectRepository.save(project);

        ProjectMembership membership = new ProjectMembership();
        membership.setProject(project);
        membership.setUser(user);
        membership.setRole(Enums.ProjectRole.OWNER);
        membershipRepository.save(membership);

        auditService.log("PROJECT_CREATED", "GameProject", project.getId(), project.getId(),
                "Created project " + project.getName());
        activityPublisher.project(project.getId(), "PROJECT_CREATED", "GameProject", project.getId());
        return toDto(project);
    }

    @Transactional(readOnly = true)
    public List<Dtos.ProjectDto> list() {
        User user = currentUserService.require();
        List<GameProject> projects = accessService.isAdmin(user)
                ? projectRepository.findAllByOrderByUpdatedAtDesc()
                : projectRepository.findVisibleToUser(user.getId());
        return projects.stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public Dtos.ProjectDetailDto detail(Long projectId) {
        GameProject project = requireProject(projectId);
        User user = currentUserService.require();
        accessService.requireRead(project, user);
        List<Dtos.MemberDto> members = membershipRepository.findByProjectId(projectId).stream()
                .map(this::toMemberDto).toList();
        return new Dtos.ProjectDetailDto(toDto(project), members, counts(projectId));
    }

    @Transactional
    public Dtos.ProjectDto update(Long projectId, Dtos.ProjectRequest request) {
        GameProject project = requireProject(projectId);
        User user = currentUserService.require();
        accessService.requireContributor(project, user);
        project.setName(request.name().trim());
        if (request.slug() != null && !request.slug().isBlank()
                && !request.slug().equalsIgnoreCase(project.getSlug())) {
            project.setSlug(uniqueSlug(request.slug()));
        }
        project.setGenre(request.genre());
        project.setPlatforms(request.platforms());
        project.setSummary(request.summary());
        if (request.status() != null) {
            project.setStatus(request.status());
        }
        if (request.accentColor() != null && !request.accentColor().isBlank()) {
            project.setAccentColor(request.accentColor());
        }
        project.setTargetEngine(request.targetEngine());
        project = projectRepository.save(project);
        auditService.log("PROJECT_UPDATED", "GameProject", project.getId(), project.getId(), "Updated project metadata");
        activityPublisher.project(project.getId(), "PROJECT_UPDATED", "GameProject", project.getId());
        return toDto(project);
    }

    @Transactional
    public Dtos.MessageResponse archive(Long projectId) {
        GameProject project = requireProject(projectId);
        User user = currentUserService.require();
        accessService.requireOwnerOrAdmin(project, user);
        project.setStatus(Enums.ProjectStatus.ARCHIVED);
        projectRepository.save(project);
        auditService.log("PROJECT_ARCHIVED", "GameProject", project.getId(), project.getId(),
                "Archived project without deleting history");
        activityPublisher.project(project.getId(), "PROJECT_ARCHIVED", "GameProject", project.getId());
        return new Dtos.MessageResponse("Project archived. Data is preserved for audit and rollback.");
    }

    @Transactional
    public Dtos.MemberDto addMember(Long projectId, Dtos.MemberRequest request) {
        GameProject project = requireProject(projectId);
        User actor = currentUserService.require();
        accessService.requireManager(project, actor);
        User target = userRepository.findByUsernameOrEmail(request.usernameOrEmail().trim(),
                        request.usernameOrEmail().trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> ApiException.notFound("No studio user matches that username or email"));
        ProjectMembership membership = membershipRepository.findByProjectIdAndUserId(projectId, target.getId())
                .orElseGet(ProjectMembership::new);
        membership.setProject(project);
        membership.setUser(target);
        membership.setRole(request.role());
        membership = membershipRepository.save(membership);
        auditService.log("MEMBER_UPSERTED", "ProjectMembership", membership.getId(), projectId,
                target.getUsername() + " -> " + request.role());
        activityPublisher.project(projectId, "MEMBER_UPSERTED", "ProjectMembership", membership.getId());
        return toMemberDto(membership);
    }

    @Transactional
    public Dtos.MessageResponse removeMember(Long projectId, Long userId) {
        GameProject project = requireProject(projectId);
        User actor = currentUserService.require();
        accessService.requireManager(project, actor);
        if (project.getCreatedBy() != null && project.getCreatedBy().getId().equals(userId)) {
            throw ApiException.badRequest("The project owner cannot be removed from the project");
        }
        membershipRepository.deleteByProjectIdAndUserId(projectId, userId);
        auditService.log("MEMBER_REMOVED", "ProjectMembership", userId, projectId, "Removed project member");
        activityPublisher.project(projectId, "MEMBER_REMOVED", "ProjectMembership", userId);
        return new Dtos.MessageResponse("Member removed");
    }

    @Transactional(readOnly = true)
    public List<Dtos.MemberDto> members(Long projectId) {
        GameProject project = requireProject(projectId);
        accessService.requireRead(project, currentUserService.require());
        return membershipRepository.findByProjectId(projectId).stream().map(this::toMemberDto).toList();
    }

    public GameProject requireProject(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> ApiException.notFound("Project not found: " + projectId));
    }

    public Dtos.ProjectDto toDto(GameProject project) {
        return new Dtos.ProjectDto(project.getId(), project.getName(), project.getSlug(), project.getGenre(),
                project.getPlatforms(), project.getSummary(), project.getStatus().name(), project.getAccentColor(),
                project.getTargetEngine(),
                project.getCreatedBy() == null ? null : project.getCreatedBy().getUsername(),
                project.getCreatedAt(), project.getUpdatedAt(),
                membershipRepository.findByProjectId(project.getId()).size(),
                documentRepository.countByProjectId(project.getId()),
                levelRepository.countByProjectId(project.getId()),
                assetRepository.countByProjectId(project.getId()),
                bugRepository.countByProjectIdAndStatus(project.getId(), Enums.BugStatus.OPEN),
                bugRepository.countByProjectIdAndStatusAndSeverityIn(project.getId(), Enums.BugStatus.OPEN,
                        List.of(Enums.BugSeverity.CRITICAL, Enums.BugSeverity.BLOCKER)));
    }

    public Map<String, Long> counts(Long projectId) {
        Map<String, Long> counts = new LinkedHashMap<>();
        counts.put("members", (long) membershipRepository.findByProjectId(projectId).size());
        counts.put("documents", documentRepository.countByProjectId(projectId));
        counts.put("characters", characterRepository.countByProjectId(projectId));
        counts.put("worlds", worldRepository.countByProjectId(projectId));
        counts.put("levels", levelRepository.countByProjectId(projectId));
        counts.put("assets", assetRepository.countByProjectId(projectId));
        counts.put("assetsApproved", assetRepository.countByProjectIdAndStatus(projectId, Enums.AssetStatus.APPROVED));
        counts.put("openBugs", bugRepository.countByProjectIdAndStatus(projectId, Enums.BugStatus.OPEN));
        counts.put("builds", buildRepository.countByProjectId(projectId));
        counts.put("releases", releaseRepository.countByProjectId(projectId));
        return counts;
    }

    private Dtos.MemberDto toMemberDto(ProjectMembership membership) {
        User user = membership.getUser();
        return new Dtos.MemberDto(membership.getId(), user.getId(), user.getUsername(), user.getDisplayName(),
                user.getEmail(), membership.getRole().name(), user.getAvatarColor());
    }

    private String uniqueSlug(String source) {
        String base = source.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
        if (base.isBlank()) {
            base = "project";
        }
        String candidate = base;
        int counter = 2;
        while (projectRepository.existsBySlug(candidate)) {
            candidate = base + "-" + counter++;
        }
        return candidate;
    }
}
