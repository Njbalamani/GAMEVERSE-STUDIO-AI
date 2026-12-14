package com.gameverse.studio.repository;

import com.gameverse.studio.domain.NarrativeRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface NarrativeRecordRepository extends JpaRepository<NarrativeRecord, Long> {
    List<NarrativeRecord> findByProjectIdOrderByUpdatedAtDesc(Long projectId);

    Optional<NarrativeRecord> findByIdAndProjectId(Long id, Long projectId);

    long countByProjectId(Long projectId);

    @Query("""
            select n from NarrativeRecord n
            where n.project.id = :projectId and
            (lower(n.title) like lower(concat('%', :q, '%')) or lower(n.content) like lower(concat('%', :q, '%')))
            order by n.updatedAt desc
            """)
    List<NarrativeRecord> search(@Param("projectId") Long projectId, @Param("q") String q);
}
