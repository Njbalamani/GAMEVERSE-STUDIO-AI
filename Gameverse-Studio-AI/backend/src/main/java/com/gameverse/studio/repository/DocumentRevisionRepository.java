package com.gameverse.studio.repository;

import com.gameverse.studio.domain.DocumentRevision;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DocumentRevisionRepository extends JpaRepository<DocumentRevision, Long> {
    List<DocumentRevision> findByDocumentIdOrderByRevisionDesc(Long documentId);
}
