package com.gameverse.studio.service;

import com.gameverse.studio.config.AppProperties;
import com.gameverse.studio.domain.AssetDependency;
import com.gameverse.studio.domain.AssetVersion;
import com.gameverse.studio.domain.Enums;
import com.gameverse.studio.domain.GameProject;
import com.gameverse.studio.domain.SceneAsset;
import com.gameverse.studio.domain.User;
import com.gameverse.studio.repository.AssetDependencyRepository;
import com.gameverse.studio.repository.AssetVersionRepository;
import com.gameverse.studio.repository.SceneAssetRepository;
import com.gameverse.studio.security.CurrentUserService;
import com.gameverse.studio.web.ApiException;
import com.gameverse.studio.web.dto.Dtos;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class AssetService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "png", "jpg", "jpeg", "webp", "gif", "svg", "ktx2", "hdr", "exr",
            "mp3", "wav", "ogg", "flac", "m4a",
            "mp4", "webm", "mov",
            "glb", "gltf", "fbx", "obj", "bin",
            "json", "txt", "md", "csv");

    private static final Map<String, String> MIME_BY_EXT = Map.ofEntries(
            Map.entry("png", "image/png"), Map.entry("jpg", "image/jpeg"), Map.entry("jpeg", "image/jpeg"),
            Map.entry("webp", "image/webp"), Map.entry("gif", "image/gif"), Map.entry("svg", "image/svg+xml"),
            Map.entry("ktx2", "image/ktx2"), Map.entry("hdr", "image/vnd.radiance"),
            Map.entry("exr", "image/x-exr"), Map.entry("mp3", "audio/mpeg"), Map.entry("wav", "audio/wav"),
            Map.entry("ogg", "audio/ogg"), Map.entry("flac", "audio/flac"), Map.entry("m4a", "audio/mp4"),
            Map.entry("mp4", "video/mp4"), Map.entry("webm", "video/webm"), Map.entry("mov", "video/quicktime"),
            Map.entry("glb", "model/gltf-binary"), Map.entry("gltf", "model/gltf+json"),
            Map.entry("fbx", "application/octet-stream"), Map.entry("obj", "text/plain"),
            Map.entry("bin", "application/octet-stream"), Map.entry("json", "application/json"),
            Map.entry("txt", "text/plain"), Map.entry("md", "text/markdown"), Map.entry("csv", "text/csv"));

    private final SceneAssetRepository assetRepository;
    private final AssetVersionRepository versionRepository;
    private final AssetDependencyRepository dependencyRepository;
    private final ProjectService projectService;
    private final ProjectAccessService accessService;
    private final CurrentUserService currentUserService;
    private final AuditService auditService;
    private final ActivityPublisher activityPublisher;
    private final AppProperties properties;
    private final Path storageRoot;

    public AssetService(SceneAssetRepository assetRepository, AssetVersionRepository versionRepository,
                        AssetDependencyRepository dependencyRepository, ProjectService projectService,
                        ProjectAccessService accessService, CurrentUserService currentUserService,
                        AuditService auditService, ActivityPublisher activityPublisher, AppProperties properties) {
        this.assetRepository = assetRepository;
        this.versionRepository = versionRepository;
        this.dependencyRepository = dependencyRepository;
        this.projectService = projectService;
        this.accessService = accessService;
        this.currentUserService = currentUserService;
        this.auditService = auditService;
        this.activityPublisher = activityPublisher;
        this.properties = properties;
        this.storageRoot = Paths.get(properties.getStorage().getDir()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(storageRoot);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to create asset storage directory: " + storageRoot, e);
        }
    }

    @Transactional(readOnly = true)
    public List<Dtos.AssetDto> list(Long projectId, String q, Enums.AssetType type, Enums.AssetStatus status) {
        GameProject project = projectService.requireProject(projectId);
        accessService.requireRead(project, currentUserService.require());
        List<SceneAsset> assets;
        if (q != null && !q.isBlank()) {
            assets = assetRepository.search(projectId, q.trim());
        } else if (type != null) {
            assets = assetRepository.findByProjectIdAndTypeOrderByNameAsc(projectId, type);
        } else if (status != null) {
            assets = assetRepository.findByProjectIdAndStatusOrderByNameAsc(projectId, status);
        } else {
            assets = assetRepository.findByProjectIdOrderByUpdatedAtDesc(projectId);
        }
        return assets.stream()
                .filter(a -> type == null || a.getType() == type)
                .filter(a -> status == null || a.getStatus() == status)
                .map(this::toDto).toList();
    }

    @Transactional
    public Dtos.AssetDto upload(Long projectId, MultipartFile file, String name, Enums.AssetType type,
                                String description, String tags, String notes) {
        GameProject project = projectService.requireProject(projectId);
        User user = currentUserService.require();
        accessService.requireContributor(project, user);
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("A non-empty file is required");
        }
        StoredFile stored = store(file);
        SceneAsset asset = new SceneAsset();
        asset.setProject(project);
        asset.setName(name == null || name.isBlank() ? stripExtension(file.getOriginalFilename()) : name.trim());
        asset.setType(type == null ? inferType(stored.extension()) : type);
        asset.setDescription(description);
        asset.setTags(tags);
        asset.setStoragePath(stored.relativePath());
        asset.setMimeType(stored.mimeType());
        asset.setFileSize(stored.size());
        asset.setStatus(Enums.AssetStatus.DRAFT);
        asset.setCurrentVersion(1);
        asset = assetRepository.save(asset);

        AssetVersion version = new AssetVersion();
        version.setAsset(asset);
        version.setVersionNumber(1);
        version.setStoragePath(stored.relativePath());
        version.setMimeType(stored.mimeType());
        version.setFileSize(stored.size());
        version.setNotes(notes == null ? "Initial upload" : notes);
        version.setChecksum(stored.checksum());
        version.setCreatedBy(user.getUsername());
        versionRepository.save(version);

        auditService.log("ASSET_UPLOADED", "SceneAsset", asset.getId(), projectId,
                asset.getName() + " (" + stored.size() + " bytes)");
        activityPublisher.project(projectId, "ASSET_UPLOADED", "SceneAsset", asset.getId());
        return toDto(asset);
    }

    @Transactional
    public Dtos.AssetDto uploadVersion(Long projectId, Long assetId, MultipartFile file, String notes) {
        GameProject project = projectService.requireProject(projectId);
        User user = currentUserService.require();
        accessService.requireContributor(project, user);
        SceneAsset asset = requireAsset(projectId, assetId);
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("A non-empty file is required");
        }
        StoredFile stored = store(file);
        int next = asset.getCurrentVersion() + 1;
        AssetVersion version = new AssetVersion();
        version.setAsset(asset);
        version.setVersionNumber(next);
        version.setStoragePath(stored.relativePath());
        version.setMimeType(stored.mimeType());
        version.setFileSize(stored.size());
        version.setNotes(notes == null ? "Version " + next : notes);
        version.setChecksum(stored.checksum());
        version.setCreatedBy(user.getUsername());
        versionRepository.save(version);

        asset.setCurrentVersion(next);
        asset.setStoragePath(stored.relativePath());
        asset.setMimeType(stored.mimeType());
        asset.setFileSize(stored.size());
        asset.setStatus(Enums.AssetStatus.DRAFT);
        asset.setApprovalNotes(null);
        asset.setApprovedBy(null);
        assetRepository.save(asset);

        auditService.log("ASSET_VERSION_UPLOADED", "SceneAsset", assetId, projectId, "Version " + next);
        activityPublisher.project(projectId, "ASSET_VERSION_UPLOADED", "SceneAsset", assetId);
        return toDto(asset);
    }

    @Transactional
    public Dtos.AssetDto updateMetadata(Long projectId, Long assetId, Dtos.AssetUpdateRequest request) {
        GameProject project = projectService.requireProject(projectId);
        accessService.requireContributor(project, currentUserService.require());
        SceneAsset asset = requireAsset(projectId, assetId);
        if (request.name() != null && !request.name().isBlank()) {
            asset.setName(request.name().trim());
        }
        if (request.type() != null) {
            asset.setType(request.type());
        }
        if (request.description() != null) {
            asset.setDescription(request.description());
        }
        if (request.tags() != null) {
            asset.setTags(request.tags());
        }
        asset = assetRepository.save(asset);
        auditService.log("ASSET_UPDATED", "SceneAsset", assetId, projectId, asset.getName());
        activityPublisher.project(projectId, "ASSET_UPDATED", "SceneAsset", assetId);
        return toDto(asset);
    }

    @Transactional
    public Dtos.AssetDto review(Long projectId, Long assetId, Enums.AssetStatus status, String notes) {
        GameProject project = projectService.requireProject(projectId);
        User user = currentUserService.require();
        accessService.requireManager(project, user);
        if (status != Enums.AssetStatus.APPROVED && status != Enums.AssetStatus.REJECTED) {
            throw ApiException.badRequest("Review status must be APPROVED or REJECTED");
        }
        SceneAsset asset = requireAsset(projectId, assetId);
        asset.setStatus(status);
        asset.setApprovalNotes(notes);
        asset.setApprovedBy(user.getUsername());
        asset = assetRepository.save(asset);
        auditService.log("ASSET_REVIEWED", "SceneAsset", assetId, projectId, status + ": " + notes);
        activityPublisher.project(projectId, "ASSET_REVIEWED", "SceneAsset", assetId);
        return toDto(asset);
    }

    @Transactional(readOnly = true)
    public List<Dtos.AssetVersionDto> versions(Long projectId, Long assetId) {
        GameProject project = projectService.requireProject(projectId);
        accessService.requireRead(project, currentUserService.require());
        requireAsset(projectId, assetId);
        return versionRepository.findByAssetIdOrderByVersionNumberDesc(assetId).stream()
                .map(v -> new Dtos.AssetVersionDto(v.getId(), v.getVersionNumber(), v.getMimeType(), v.getFileSize(),
                        v.getNotes(), v.getChecksum(), v.getCreatedBy(),
                        "/api/projects/" + projectId + "/assets/" + assetId + "/content?version=" + v.getVersionNumber(),
                        v.getCreatedAt()))
                .toList();
    }

    @Transactional
    public Dtos.DependencyDto addDependency(Long projectId, Long assetId, Dtos.DependencyRequest request) {
        GameProject project = projectService.requireProject(projectId);
        accessService.requireContributor(project, currentUserService.require());
        SceneAsset asset = requireAsset(projectId, assetId);
        SceneAsset target = requireAsset(projectId, request.dependsOnAssetId());
        if (asset.getId().equals(target.getId())) {
            throw ApiException.badRequest("An asset cannot depend on itself");
        }
        if (dependencyRepository.existsByAssetIdAndDependsOnAssetId(assetId, target.getId())) {
            throw ApiException.conflict("Dependency already exists");
        }
        if (wouldCreateCycle(assetId, target.getId())) {
            throw ApiException.badRequest("Dependency would create a cycle");
        }
        AssetDependency dependency = new AssetDependency();
        dependency.setAsset(asset);
        dependency.setDependsOnAsset(target);
        dependency.setKind(request.kind() == null ? Enums.DependencyKind.OTHER : request.kind());
        dependency.setNotes(request.notes());
        dependency = dependencyRepository.save(dependency);
        auditService.log("ASSET_DEPENDENCY_ADDED", "AssetDependency", dependency.getId(), projectId,
                asset.getName() + " -> " + target.getName());
        activityPublisher.project(projectId, "ASSET_DEPENDENCY_ADDED", "AssetDependency", dependency.getId());
        return toDependencyDto(dependency);
    }

    @Transactional(readOnly = true)
    public List<Dtos.DependencyDto> dependencies(Long projectId, Long assetId) {
        GameProject project = projectService.requireProject(projectId);
        accessService.requireRead(project, currentUserService.require());
        requireAsset(projectId, assetId);
        return dependencyRepository.findByAssetId(assetId).stream().map(this::toDependencyDto).toList();
    }

    @Transactional
    public void removeDependency(Long projectId, Long assetId, Long dependencyId) {
        GameProject project = projectService.requireProject(projectId);
        accessService.requireContributor(project, currentUserService.require());
        SceneAsset asset = requireAsset(projectId, assetId);
        AssetDependency dependency = dependencyRepository.findById(dependencyId)
                .orElseThrow(() -> ApiException.notFound("Dependency not found"));
        if (!dependency.getAsset().getId().equals(asset.getId())) {
            throw ApiException.badRequest("Dependency does not belong to this asset");
        }
        dependencyRepository.delete(dependency);
        auditService.log("ASSET_DEPENDENCY_REMOVED", "AssetDependency", dependencyId, projectId,
                asset.getName());
    }

    @Transactional(readOnly = true)
    public StoredContent content(Long projectId, Long assetId, Integer versionNumber, boolean download) {
        GameProject project = projectService.requireProject(projectId);
        accessService.requireRead(project, currentUserService.require());
        SceneAsset asset = requireAsset(projectId, assetId);
        String relativePath;
        String mime;
        String filename;
        if (versionNumber != null) {
            AssetVersion version = versionRepository.findByAssetIdAndVersionNumber(assetId, versionNumber)
                    .orElseThrow(() -> ApiException.notFound("Asset version not found"));
            relativePath = version.getStoragePath();
            mime = version.getMimeType();
            filename = asset.getName() + "-v" + version.getVersionNumber() + extensionOf(relativePath);
        } else {
            relativePath = asset.getStoragePath();
            mime = asset.getMimeType();
            filename = asset.getName() + extensionOf(relativePath);
        }
        if (relativePath == null) {
            throw ApiException.notFound("Asset has no stored file");
        }
        Path resolved = safeResolve(relativePath);
        if (!Files.exists(resolved)) {
            throw ApiException.notFound("Stored asset file is missing on disk");
        }
        Resource resource = new FileSystemResource(resolved);
        return new StoredContent(resource, mime == null ? "application/octet-stream" : mime, filename, download);
    }

    public SceneAsset requireAsset(Long projectId, Long assetId) {
        return assetRepository.findByIdAndProjectId(assetId, projectId)
                .orElseThrow(() -> ApiException.notFound("Asset not found"));
    }

    private boolean wouldCreateCycle(Long assetId, Long targetId) {
        return dependsOn(targetId, assetId, 0);
    }

    private boolean dependsOn(Long current, Long lookingFor, int depth) {
        if (depth > 50) {
            return true;
        }
        if (current.equals(lookingFor)) {
            return true;
        }
        return dependencyRepository.findByAssetId(current).stream()
                .anyMatch(dep -> dependsOn(dep.getDependsOnAsset().getId(), lookingFor, depth + 1));
    }

    private StoredFile store(MultipartFile file) {
        String original = file.getOriginalFilename() == null ? "asset" : file.getOriginalFilename();
        String extension = extensionOf(original).replace(".", "").toLowerCase(Locale.ROOT);
        if (extension.isBlank() || !ALLOWED_EXTENSIONS.contains(extension)) {
            throw ApiException.badRequest("Unsupported file type. Allowed extensions: " + ALLOWED_EXTENSIONS);
        }
        LocalDate today = LocalDate.now();
        String relativeDir = today.getYear() + "/" + String.format("%02d", today.getMonthValue());
        Path dir = storageRoot.resolve(relativeDir);
        String filename = UUID.randomUUID() + "." + extension;
        Path target = dir.resolve(filename).normalize();
        if (!target.startsWith(storageRoot)) {
            throw ApiException.badRequest("Invalid storage path");
        }
        try {
            Files.createDirectories(dir);
            byte[] bytes;
            try (InputStream input = file.getInputStream()) {
                bytes = input.readAllBytes();
            }
            Files.copy(new java.io.ByteArrayInputStream(bytes), target, StandardCopyOption.REPLACE_EXISTING);
            String checksum = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
            String mime = file.getContentType();
            if (mime == null || mime.isBlank() || "application/octet-stream".equals(mime)) {
                mime = MIME_BY_EXT.getOrDefault(extension, "application/octet-stream");
            }
            return new StoredFile(relativeDir + "/" + filename, extension, mime, (long) bytes.length, checksum);
        } catch (Exception e) {
            throw new IllegalStateException("Unable to store uploaded file", e);
        }
    }

    private Path safeResolve(String relative) {
        Path resolved = storageRoot.resolve(relative).normalize();
        if (!resolved.startsWith(storageRoot)) {
            throw ApiException.badRequest("Invalid asset path");
        }
        return resolved;
    }

    private Enums.AssetType inferType(String extension) {
        return switch (extension) {
            case "png", "jpg", "jpeg", "webp", "gif", "svg", "ktx2", "hdr", "exr" -> Enums.AssetType.TEXTURE;
            case "mp3", "wav", "ogg", "flac", "m4a" -> Enums.AssetType.AUDIO;
            case "mp4", "webm", "mov" -> Enums.AssetType.VIDEO;
            case "glb", "gltf", "fbx", "obj", "bin" -> Enums.AssetType.MODEL_3D;
            default -> Enums.AssetType.OTHER;
        };
    }

    private String stripExtension(String filename) {
        if (filename == null) {
            return "Asset";
        }
        int idx = filename.lastIndexOf('.');
        return idx > 0 ? filename.substring(0, idx) : filename;
    }

    private String extensionOf(String filename) {
        if (filename == null) {
            return "";
        }
        int idx = filename.lastIndexOf('.');
        return idx >= 0 ? filename.substring(idx) : "";
    }

    private Dtos.AssetDto toDto(SceneAsset a) {
        String base = "/api/projects/" + a.getProject().getId() + "/assets/" + a.getId();
        String preview = isPreviewable(a.getMimeType()) ? base + "/content" : null;
        return new Dtos.AssetDto(a.getId(), a.getProject().getId(), a.getName(), a.getType().name(),
                a.getDescription(), a.getTags(), a.getMimeType(), a.getFileSize(), a.getStatus().name(),
                a.getCurrentVersion(), a.getApprovalNotes(), a.getApprovedBy(), preview,
                base + "/content?download=true", a.getCreatedAt(), a.getUpdatedAt());
    }

    private boolean isPreviewable(String mime) {
        if (mime == null) {
            return false;
        }
        return mime.startsWith("image/") || mime.startsWith("audio/") || mime.startsWith("video/")
                || mime.equals("model/gltf-binary") || mime.equals("model/gltf+json");
    }

    private Dtos.DependencyDto toDependencyDto(AssetDependency d) {
        return new Dtos.DependencyDto(d.getId(), d.getAsset().getId(), d.getDependsOnAsset().getId(),
                d.getDependsOnAsset().getName(), d.getKind().name(), d.getNotes());
    }

    public Map<String, Long> assetTypeCounts(Long projectId) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (Enums.AssetType type : Enums.AssetType.values()) {
            counts.put(type.name(), (long) assetRepository
                    .findByProjectIdAndTypeOrderByNameAsc(projectId, type).size());
        }
        return counts;
    }

    public record StoredContent(Resource resource, String mimeType, String filename, boolean download) {
    }

    private record StoredFile(String relativePath, String extension, String mimeType, long size, String checksum) {
    }
}
