package com.gameverse.studio.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
@Table(name = "project_membership",
        uniqueConstraints = @UniqueConstraint(name = "uk_membership_project_user", columnNames = {"project_id", "user_id"}),
        indexes = {
                @Index(name = "idx_membership_project", columnList = "project_id"),
                @Index(name = "idx_membership_user", columnList = "user_id")
        })
@Getter
@Setter
@NoArgsConstructor
public class ProjectMembership extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private GameProject project;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Enums.ProjectRole role = Enums.ProjectRole.VIEWER;
}
