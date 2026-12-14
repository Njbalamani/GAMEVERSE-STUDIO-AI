package com.gameverse.studio.repository;

import com.gameverse.studio.domain.SceneVersion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SceneVersionRepository extends JpaRepository<SceneVersion, Long> {
    List<SceneVersion> findByWorldIdOrderByVersionNumberDesc(Long worldId);

    Optional<SceneVersion> findByWorldIdAndVersionNumber(Long worldId, int versionNumber);

    @Query("select coalesce(max(v.versionNumber), 0) from SceneVersion v where v.world.id = :worldId")
    int maxVersion(@Param("worldId") Long worldId);
}
