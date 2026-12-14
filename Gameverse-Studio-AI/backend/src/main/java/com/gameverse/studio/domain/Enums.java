package com.gameverse.studio.domain;

public final class Enums {

    private Enums() {
    }

    public enum ProjectStatus {
        CONCEPT, PROTOTYPE, PRODUCTION, POLISH, RELEASED, ARCHIVED
    }

    public enum ProjectRole {
        OWNER, MANAGER, DESIGNER, DEVELOPER, ARTIST, TESTER, VIEWER
    }

    public enum DocumentType {
        DESIGN_DOC, LORE, SPEC, MEETING_NOTES, TECH_DOC
    }

    public enum AssetType {
        MODEL_3D, TEXTURE, ANIMATION, AUDIO, MUSIC, VIDEO, OTHER
    }

    public enum AssetStatus {
        DRAFT, IN_REVIEW, APPROVED, REJECTED, ARCHIVED
    }

    public enum DependencyKind {
        TEXTURE, RIG, ANIMATION, AUDIO, MATERIAL, OTHER
    }

    public enum ApprovalStatus {
        DRAFT, IN_REVIEW, APPROVED, REJECTED
    }

    public enum LevelDifficulty {
        EASY, NORMAL, HARD, NIGHTMARE, CUSTOM
    }

    public enum NarrativeKind {
        STORYLINE, DIALOGUE, QUEST_DESCRIPTION, LORE_NOTE, CUTSCENE
    }

    public enum NarrativeStatus {
        DRAFT, AI_GENERATED, IN_REVIEW, APPROVED, REJECTED
    }

    public enum QuestStatus {
        DRAFT, IN_REVIEW, APPROVED, ARCHIVED
    }

    public enum TestCategory {
        FUNCTIONAL, PERFORMANCE, REGRESSION, MULTIPLAYER, UI, SECURITY
    }

    public enum TestPriority {
        LOW, MEDIUM, HIGH, CRITICAL
    }

    public enum ExecutionStatus {
        PASSED, FAILED, BLOCKED, SKIPPED
    }

    public enum BugSeverity {
        LOW, MEDIUM, HIGH, CRITICAL, BLOCKER
    }

    public enum BugStatus {
        OPEN, TRIAGED, IN_PROGRESS, RESOLVED, CLOSED, WONT_FIX
    }

    public enum BuildChannel {
        DEV, QA, STAGING, PRODUCTION, HOTFIX
    }

    public enum BuildStatus {
        QUEUED, BUILDING, READY, FAILED, DEPRECATED
    }

    public enum ReleaseStatus {
        DRAFT, IN_REVIEW, APPROVED, PUBLISHED, ROLLED_BACK
    }

    public enum MetricSource {
        SYNTHETIC, LIVE_IMPORT
    }

    public enum ServerHealth {
        HEALTHY, DEGRADED, DOWN
    }

    public enum AnalysisType {
        SUMMARIZE, CLASSIFY_ASSET, SEMANTIC_SEARCH, BUG_CLASSIFY, CRASH_ANALYZE, NARRATIVE_CHECK, RELEASE_RISK
    }
}
