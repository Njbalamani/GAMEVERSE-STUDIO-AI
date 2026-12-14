package com.gameverse.studio.service;

import com.gameverse.studio.domain.BuildRecord;
import com.gameverse.studio.domain.Enums;
import com.gameverse.studio.domain.GameProject;
import com.gameverse.studio.domain.ReleaseRecord;
import com.gameverse.studio.domain.User;
import com.gameverse.studio.repository.BuildRecordRepository;
import com.gameverse.studio.repository.ReleaseRecordRepository;
import com.gameverse.studio.security.CurrentUserService;
import com.gameverse.studio.web.ApiException;
import com.gameverse.studio.web.dto.Dtos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ReleaseService {

    private static final Map<Enums.ReleaseStatus, Set<Enums.ReleaseStatus>> TRANSITIONS = new EnumMap<>(Enums.ReleaseStatus.class);

    static {
        TRANSITIONS.put(Enums.ReleaseStatus.DRAFT, Set.of(Enums.ReleaseStatus.IN_REVIEW, Enums.ReleaseStatus.APPROVED));
        TRANSITIONS.put(Enums.ReleaseStatus.IN_REVIEW, Set.of(Enums.ReleaseStatus.APPROVED, Enums.ReleaseStatus.DRAFT,
                Enums.ReleaseStatus.ROLLED_BACK));
        TRANSITIONS.put(Enums.ReleaseStatus.APPROVED, Set.of(Enums.ReleaseStatus.PUBLISHED, Enums.ReleaseStatus.IN_REVIEW));
        TRANSITIONS.put(Enums.ReleaseStatus.PUBLISHED, Set.of(Enums.ReleaseStatus.ROLLED_BACK));
        TRANSITIONS.put(Enums.ReleaseStatus.ROLLED_BACK, Set.of(Enums.ReleaseStatus.DRAFT));
    }

    private final BuildRecordRepository buildRepository;
    private final ReleaseRecordRepository releaseRepository;
    private final ProjectService projectService;
    private final ProjectAccessService accessService;
    private final CurrentUserService currentUserService;
    private final AuditService auditService;
    private final ActivityPublisher activityPublisher;

    public ReleaseService(BuildRecordRepository buildRepository, ReleaseRecordRepository releaseRepository,
                          ProjectService projectService, ProjectAccessService accessService,
                          CurrentUserService currentUserService, AuditService auditService,
                          ActivityPublisher activityPublisher) {
        this.buildRepository = buildRepository;
        this.releaseRepository = releaseRepository;
        this.projectService = projectService;
        this.accessService = accessService;
        this.currentUserService = currentUserService;
        this.auditService = auditService;
        this.activityPublisher = activityPublisher;
    }

    @Transactional(readOnly = true)
    public List<Dtos.BuildDto> listBuilds(Long projectId) {
        GameProject project = projectService.requireProject(projectId);
        accessService.requireRead(project, currentUserService.require());
        return buildRepository.findByProjectIdOrderByCreatedAtDesc(projectId).stream().map(this::toBuildDto).toList();
    }

    @Transactional
    public Dtos.BuildDto createBuild(Long projectId, Dtos.BuildRequest request) {
        GameProject project = projectService.requireProject(projectId);
        User user = currentUserService.require();
        accessService.requireContributor(project, user);
        BuildRecord build = new BuildRecord();
        build.setProject(project);
        applyBuild(build, request);
        build.setCreatedBy(user.getUsername());
        build = buildRepository.save(build);
        auditService.log("BUILD_REGISTERED", "BuildRecord", build.getId(), projectId,
                "Version " + build.getVersion() + " (" + build.getChannel() + ")");
        activityPublisher.project(projectId, "BUILD_REGISTERED", "BuildRecord", build.getId());
        return toBuildDto(build);
    }

    @Transactional
    public Dtos.BuildDto ingestBuildWebhook(Long projectId, Dtos.BuildWebhookRequest request) {
        GameProject project = projectService.requireProject(projectId);
        BuildRecord build = new BuildRecord();
        build.setProject(project);
        build.setVersion(request.version());
        build.setChannel(request.channel());
        build.setPlatform(request.platform());
        build.setStatus(request.status());
        build.setArtifactUrl(request.artifactUrl());
        build.setCommitHash(request.commitHash());
        build.setBuildSystem(request.buildSystem() == null ? "external-adapter" : request.buildSystem());
        build.setNotes(request.notes());
        build.setCreatedBy("build-adapter");
        build = buildRepository.save(build);
        auditService.logAs("build-adapter", "BUILD_INGESTED", "BuildRecord", build.getId(), projectId,
                "External build webhook: " + build.getVersion());
        activityPublisher.project(projectId, "BUILD_INGESTED", "BuildRecord", build.getId());
        return toBuildDto(build);
    }

    @Transactional
    public Dtos.BuildDto updateBuildStatus(Long projectId, Long buildId, Enums.BuildStatus status) {
        GameProject project = projectService.requireProject(projectId);
        accessService.requireContributor(project, currentUserService.require());
        BuildRecord build = requireBuild(projectId, buildId);
        build.setStatus(status);
        build = buildRepository.save(build);
        auditService.log("BUILD_STATUS_UPDATED", "BuildRecord", buildId, projectId,
                build.getVersion() + " -> " + status);
        activityPublisher.project(projectId, "BUILD_STATUS_UPDATED", "BuildRecord", buildId);
        return toBuildDto(build);
    }

    @Transactional(readOnly = true)
    public List<Dtos.ReleaseDto> listReleases(Long projectId) {
        GameProject project = projectService.requireProject(projectId);
        accessService.requireRead(project, currentUserService.require());
        return releaseRepository.findByProjectIdOrderByCreatedAtDesc(projectId).stream()
                .map(this::toReleaseDto).toList();
    }

    @Transactional
    public Dtos.ReleaseDto createRelease(Long projectId, Dtos.ReleaseRequest request) {
        GameProject project = projectService.requireProject(projectId);
        accessService.requireContributor(project, currentUserService.require());
        ReleaseRecord release = new ReleaseRecord();
        release.setProject(project);
        release.setVersion(request.version());
        release.setChannel(request.channel() == null ? Enums.BuildChannel.STAGING : request.channel());
        if (request.buildId() != null) {
            release.setBuild(requireBuild(projectId, request.buildId()));
        }
        release.setReleaseNotes(request.releaseNotes());
        release.setRollbackNotes(request.rollbackNotes());
        release.setStatus(Enums.ReleaseStatus.DRAFT);
        release = releaseRepository.save(release);
        auditService.log("RELEASE_CREATED", "ReleaseRecord", release.getId(), projectId,
                "Release " + release.getVersion());
        activityPublisher.project(projectId, "RELEASE_CREATED", "ReleaseRecord", release.getId());
        return toReleaseDto(release);
    }

    @Transactional
    public Dtos.ReleaseDto transition(Long projectId, Long releaseId, Dtos.ReleaseUpdateRequest request) {
        GameProject project = projectService.requireProject(projectId);
        User user = currentUserService.require();
        ReleaseRecord release = requireRelease(projectId, releaseId);
        if (request.status() == Enums.ReleaseStatus.APPROVED || request.status() == Enums.ReleaseStatus.PUBLISHED
                || request.status() == Enums.ReleaseStatus.ROLLED_BACK) {
            accessService.requireManager(project, user);
        } else {
            accessService.requireContributor(project, user);
        }
        Set<Enums.ReleaseStatus> allowed = TRANSITIONS.getOrDefault(release.getStatus(), Set.of());
        if (!allowed.contains(request.status())) {
            throw ApiException.badRequest("Invalid release transition: " + release.getStatus() + " -> " + request.status());
        }
        release.setStatus(request.status());
        if (request.releaseNotes() != null) {
            release.setReleaseNotes(request.releaseNotes());
        }
        if (request.rollbackNotes() != null) {
            release.setRollbackNotes(request.rollbackNotes());
        }
        if (request.status() == Enums.ReleaseStatus.APPROVED) {
            release.setApprovedBy(request.approvedBy() == null || request.approvedBy().isBlank()
                    ? user.getUsername() : request.approvedBy());
        }
        if (request.status() == Enums.ReleaseStatus.PUBLISHED) {
            release.setDeployedAt(Instant.now());
            if (release.getApprovedBy() == null) {
                release.setApprovedBy(user.getUsername());
            }
        }
        if (request.status() == Enums.ReleaseStatus.ROLLED_BACK) {
            String note = "Rolled back at " + Instant.now() + " by " + user.getUsername();
            release.setRollbackNotes(release.getRollbackNotes() == null || release.getRollbackNotes().isBlank()
                    ? note : release.getRollbackNotes() + "\n" + note);
        }
        release = releaseRepository.save(release);
        auditService.log("RELEASE_TRANSITION", "ReleaseRecord", release.getId(), projectId,
                release.getVersion() + " -> " + request.status());
        activityPublisher.project(projectId, "RELEASE_TRANSITION", "ReleaseRecord", release.getId());
        return toReleaseDto(release);
    }

    public BuildRecord requireBuild(Long projectId, Long buildId) {
        return buildRepository.findByIdAndProjectId(buildId, projectId)
                .orElseThrow(() -> ApiException.notFound("Build not found"));
    }

    public ReleaseRecord requireRelease(Long projectId, Long releaseId) {
        return releaseRepository.findByIdAndProjectId(releaseId, projectId)
                .orElseThrow(() -> ApiException.notFound("Release not found"));
    }

    private void applyBuild(BuildRecord build, Dtos.BuildRequest request) {
        build.setVersion(request.version());
        build.setChannel(request.channel());
        build.setPlatform(request.platform());
        build.setStatus(request.status() == null ? Enums.BuildStatus.QUEUED : request.status());
        build.setArtifactUrl(request.artifactUrl());
        build.setCommitHash(request.commitHash());
        build.setBuildSystem(request.buildSystem() == null ? "external-adapter" : request.buildSystem());
        build.setNotes(request.notes());
    }

    private Dtos.BuildDto toBuildDto(BuildRecord b) {
        return new Dtos.BuildDto(b.getId(), b.getProject().getId(), b.getVersion(), b.getChannel().name(),
                b.getPlatform(), b.getStatus().name(), b.getArtifactUrl(), b.getCommitHash(), b.getBuildSystem(),
                b.getNotes(), b.getCreatedBy(), b.getCreatedAt());
    }

    private Dtos.ReleaseDto toReleaseDto(ReleaseRecord r) {
        return new Dtos.ReleaseDto(r.getId(), r.getProject().getId(),
                r.getBuild() == null ? null : r.getBuild().getId(),
                r.getBuild() == null ? null : r.getBuild().getVersion(),
                r.getVersion(), r.getChannel().name(), r.getStatus().name(), r.getReleaseNotes(),
                r.getRollbackNotes(), r.getApprovedBy(), r.getDeployedAt(), r.getCreatedAt(), r.getUpdatedAt());
    }
}
