package com.gameverse.studio.repository;

import com.gameverse.studio.domain.GameDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface GameDocumentRepository extends JpaRepository<GameDocument, Long> {
    List<GameDocument> findByProjectIdOrderByUpdatedAtDesc(Long projectId);

    Optional<GameDocument> findByIdAndProjectId(Long id, Long projectId);

    long countByProjectId(Long projectId);

    @Query("""
            select d from GameDocument d
            where d.project.id = :projectId and
            (lower(d.title) like lower(concat('%', :q, '%')) or lower(d.content) like lower(concat('%', :q, '%'))
             or lower(d.summary) like lower(concat('%', :q, '%')))
            order by d.updatedAt desc
            """)
    List<GameDocument> search(@Param("projectId") Long projectId, @Param("q") String q);
}
