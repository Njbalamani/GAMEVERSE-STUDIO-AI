package com.gameverse.studio.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "document_revision",
        uniqueConstraints = @UniqueConstraint(name = "uk_document_revision", columnNames = {"document_id", "revision"}),
        indexes = @Index(name = "idx_document_revision_document", columnList = "document_id"))
@Getter
@Setter
@NoArgsConstructor
public class DocumentRevision extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "document_id", nullable = false)
    private GameDocument document;

    @Column(nullable = false)
    private int revision;

    @Column(nullable = false, length = 240)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String content;

    @Column(columnDefinition = "TEXT")
    private String summary;

    @Column(length = 120)
    private String editedBy;
}
