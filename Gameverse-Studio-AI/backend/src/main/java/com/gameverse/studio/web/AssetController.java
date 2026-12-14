package com.gameverse.studio.web;

import com.gameverse.studio.domain.Enums;
import com.gameverse.studio.service.AssetService;
import com.gameverse.studio.web.dto.Dtos;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/projects/{projectId}/assets")
public class AssetController {

    private final AssetService assetService;

    public AssetController(AssetService assetService) {
        this.assetService = assetService;
    }

    @GetMapping
    public List<Dtos.AssetDto> list(@PathVariable Long projectId,
                                    @RequestParam(required = false) String q,
                                    @RequestParam(required = false) Enums.AssetType type,
                                    @RequestParam(required = false) Enums.AssetStatus status) {
        return assetService.list(projectId, q, type, status);
    }

    @GetMapping("/stats")
    public Map<String, Long> stats(@PathVariable Long projectId) {
        return assetService.assetTypeCounts(projectId);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Dtos.AssetDto upload(@PathVariable Long projectId,
                                @RequestPart("file") MultipartFile file,
                                @RequestParam(required = false) String name,
                                @RequestParam(required = false) Enums.AssetType type,
                                @RequestParam(required = false) String description,
                                @RequestParam(required = false) String tags,
                                @RequestParam(required = false) String notes) {
        return assetService.upload(projectId, file, name, type, description, tags, notes);
    }

    @PutMapping("/{assetId}")
    public Dtos.AssetDto update(@PathVariable Long projectId, @PathVariable Long assetId,
                                @Valid @RequestBody Dtos.AssetUpdateRequest request) {
        return assetService.updateMetadata(projectId, assetId, request);
    }

    @PostMapping(value = "/{assetId}/versions", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Dtos.AssetDto uploadVersion(@PathVariable Long projectId, @PathVariable Long assetId,
                                       @RequestPart("file") MultipartFile file,
                                       @RequestParam(required = false) String notes) {
        return assetService.uploadVersion(projectId, assetId, file, notes);
    }

    @GetMapping("/{assetId}/versions")
    public List<Dtos.AssetVersionDto> versions(@PathVariable Long projectId, @PathVariable Long assetId) {
        return assetService.versions(projectId, assetId);
    }

    @PostMapping("/{assetId}/review")
    public Dtos.AssetDto review(@PathVariable Long projectId, @PathVariable Long assetId,
                                @Valid @RequestBody Dtos.AssetReviewRequest request) {
        return assetService.review(projectId, assetId, request.status(), request.notes());
    }

    @GetMapping("/{assetId}/dependencies")
    public List<Dtos.DependencyDto> dependencies(@PathVariable Long projectId, @PathVariable Long assetId) {
        return assetService.dependencies(projectId, assetId);
    }

    @PostMapping("/{assetId}/dependencies")
    public Dtos.DependencyDto addDependency(@PathVariable Long projectId, @PathVariable Long assetId,
                                            @Valid @RequestBody Dtos.DependencyRequest request) {
        return assetService.addDependency(projectId, assetId, request);
    }

    @DeleteMapping("/{assetId}/dependencies/{dependencyId}")
    public Dtos.MessageResponse removeDependency(@PathVariable Long projectId, @PathVariable Long assetId,
                                                 @PathVariable Long dependencyId) {
        assetService.removeDependency(projectId, assetId, dependencyId);
        return new Dtos.MessageResponse("Dependency removed");
    }

    @GetMapping("/{assetId}/content")
    public ResponseEntity<Resource> content(@PathVariable Long projectId, @PathVariable Long assetId,
                                            @RequestParam(required = false) Integer version,
                                            @RequestParam(required = false, defaultValue = "false") boolean download) {
        AssetService.StoredContent content = assetService.content(projectId, assetId, version, download);
        ContentDisposition disposition = (download ? ContentDisposition.attachment() : ContentDisposition.inline())
                .filename(content.filename(), StandardCharsets.UTF_8)
                .build();
        MediaType mediaType;
        try {
            mediaType = MediaType.parseMediaType(content.mimeType());
        } catch (Exception e) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header(HttpHeaders.CACHE_CONTROL, "private, max-age=60")
                .body(content.resource());
    }
}
