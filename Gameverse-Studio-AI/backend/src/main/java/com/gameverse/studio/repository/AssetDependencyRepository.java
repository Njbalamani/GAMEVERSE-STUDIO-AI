package com.gameverse.studio.repository;

import com.gameverse.studio.domain.AssetDependency;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AssetDependencyRepository extends JpaRepository<AssetDependency, Long> {
    List<AssetDependency> findByAssetId(Long assetId);

    List<AssetDependency> findByDependsOnAssetId(Long dependsOnAssetId);

    boolean existsByAssetIdAndDependsOnAssetId(Long assetId, Long dependsOnAssetId);
}
