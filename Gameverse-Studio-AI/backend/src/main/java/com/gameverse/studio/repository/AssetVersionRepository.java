package com.gameverse.studio.repository;

import com.gameverse.studio.domain.AssetVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AssetVersionRepository extends JpaRepository<AssetVersion, Long> {
    List<AssetVersion> findByAssetIdOrderByVersionNumberDesc(Long assetId);

    Optional<AssetVersion> findByAssetIdAndVersionNumber(Long assetId, int versionNumber);
}
