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
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "asset_dependency", indexes = {
        @Index(name = "idx_dependency_asset", columnList = "asset_id"),
        @Index(name = "idx_dependency_target", columnList = "depends_on_asset_id")
})
@Getter
@Setter
@NoArgsConstructor
public class AssetDependency extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asset_id", nullable = false)
    private SceneAsset asset;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "depends_on_asset_id", nullable = false)
    private SceneAsset dependsOnAsset;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Enums.DependencyKind kind = Enums.DependencyKind.OTHER;

    @Column(length = 400)
    private String notes;
}
