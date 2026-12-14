package com.gameverse.studio.repository;

import com.gameverse.studio.domain.Enums;
import com.gameverse.studio.domain.SceneAsset;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SceneAssetRepository extends JpaRepository<SceneAsset, Long> {
    List<SceneAsset> findByProjectIdOrderByUpdatedAtDesc(Long projectId);

    Optional<SceneAsset> findByIdAndProjectId(Long id, Long projectId);

    List<SceneAsset> findByProjectIdAndTypeOrderByNameAsc(Long projectId, Enums.AssetType type);

    List<SceneAsset> findByProjectIdAndStatusOrderByNameAsc(Long projectId, Enums.AssetStatus status);

    long countByProjectId(Long projectId);

    long countByProjectIdAndStatus(Long projectId, Enums.AssetStatus status);

    @Query("""
            select a from SceneAsset a
            where a.project.id = :projectId and (
              lower(a.name) like lower(concat('%', :q, '%')) or
              lower(a.description) like lower(concat('%', :q, '%')) or
              lower(a.tags) like lower(concat('%', :q, '%')))
            order by a.updatedAt desc
            """)
    List<SceneAsset> search(@Param("projectId") Long projectId, @Param("q") String q);
}
