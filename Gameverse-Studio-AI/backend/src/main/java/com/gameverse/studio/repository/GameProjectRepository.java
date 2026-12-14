package com.gameverse.studio.repository;

import com.gameverse.studio.domain.GameProject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface GameProjectRepository extends JpaRepository<GameProject, Long> {
    Optional<GameProject> findBySlug(String slug);

    boolean existsBySlug(String slug);

    List<GameProject> findAllByOrderByUpdatedAtDesc();

    @Query("""
            select distinct p from GameProject p
            left join ProjectMembership m on m.project.id = p.id
            where m.user.id = :userId or p.createdBy.id = :userId
            order by p.updatedAt desc
            """)
    List<GameProject> findVisibleToUser(@Param("userId") Long userId);

    @Query("select p from GameProject p where lower(p.name) like lower(concat('%', :q, '%')) or lower(p.summary) like lower(concat('%', :q, '%'))")
    List<GameProject> search(@Param("q") String q);
}
