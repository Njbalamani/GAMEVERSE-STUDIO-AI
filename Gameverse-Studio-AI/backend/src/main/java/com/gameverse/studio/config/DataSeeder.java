package com.gameverse.studio.config;

import com.gameverse.studio.domain.AssetDependency;
import com.gameverse.studio.domain.AssetVersion;
import com.gameverse.studio.domain.BuildRecord;
import com.gameverse.studio.domain.DocumentRevision;
import com.gameverse.studio.domain.Enums;
import com.gameverse.studio.domain.GameCharacter;
import com.gameverse.studio.domain.GameDocument;
import com.gameverse.studio.domain.GameLevel;
import com.gameverse.studio.domain.GameProject;
import com.gameverse.studio.domain.GameWorld;
import com.gameverse.studio.domain.MultiplayerMetric;
import com.gameverse.studio.domain.NarrativeRecord;
import com.gameverse.studio.domain.ProjectMembership;
import com.gameverse.studio.domain.Quest;
import com.gameverse.studio.domain.ReleaseRecord;
import com.gameverse.studio.domain.SceneAsset;
import com.gameverse.studio.domain.SceneVersion;
import com.gameverse.studio.domain.TestCase;
import com.gameverse.studio.domain.User;
import com.gameverse.studio.repository.AssetDependencyRepository;
import com.gameverse.studio.repository.AssetVersionRepository;
import com.gameverse.studio.repository.BuildRecordRepository;
import com.gameverse.studio.repository.DocumentRevisionRepository;
import com.gameverse.studio.repository.GameCharacterRepository;
import com.gameverse.studio.repository.GameDocumentRepository;
import com.gameverse.studio.repository.GameLevelRepository;
import com.gameverse.studio.repository.GameProjectRepository;
import com.gameverse.studio.repository.GameWorldRepository;
import com.gameverse.studio.repository.MultiplayerMetricRepository;
import com.gameverse.studio.repository.NarrativeRecordRepository;
import com.gameverse.studio.repository.ProjectMembershipRepository;
import com.gameverse.studio.repository.QuestRepository;
import com.gameverse.studio.repository.ReleaseRecordRepository;
import com.gameverse.studio.repository.SceneAssetRepository;
import com.gameverse.studio.repository.SceneVersionRepository;
import com.gameverse.studio.repository.TestCaseRepository;
import com.gameverse.studio.repository.UserRepository;
import com.gameverse.studio.support.SceneTemplates;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import java.util.Random;

@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final AppProperties properties;
    private final UserRepository userRepository;
    private final ProjectMembershipRepository membershipRepository;
    private final GameProjectRepository projectRepository;
    private final GameDocumentRepository documentRepository;
    private final DocumentRevisionRepository revisionRepository;
    private final GameCharacterRepository characterRepository;
    private final GameWorldRepository worldRepository;
    private final SceneVersionRepository sceneVersionRepository;
    private final GameLevelRepository levelRepository;
    private final NarrativeRecordRepository narrativeRepository;
    private final QuestRepository questRepository;
    private final TestCaseRepository testCaseRepository;
    private final BuildRecordRepository buildRepository;
    private final ReleaseRecordRepository releaseRepository;
    private final SceneAssetRepository assetRepository;
    private final AssetVersionRepository assetVersionRepository;
    private final AssetDependencyRepository dependencyRepository;
    private final MultiplayerMetricRepository metricRepository;
    private final PasswordEncoder passwordEncoder;
    private final SceneTemplates sceneTemplates;

    public DataSeeder(AppProperties properties, UserRepository userRepository,
                      ProjectMembershipRepository membershipRepository, GameProjectRepository projectRepository,
                      GameDocumentRepository documentRepository, DocumentRevisionRepository revisionRepository,
                      GameCharacterRepository characterRepository, GameWorldRepository worldRepository,
                      SceneVersionRepository sceneVersionRepository, GameLevelRepository levelRepository,
                      NarrativeRecordRepository narrativeRepository, QuestRepository questRepository,
                      TestCaseRepository testCaseRepository, BuildRecordRepository buildRepository,
                      ReleaseRecordRepository releaseRepository, SceneAssetRepository assetRepository,
                      AssetVersionRepository assetVersionRepository, AssetDependencyRepository dependencyRepository,
                      MultiplayerMetricRepository metricRepository, PasswordEncoder passwordEncoder,
                      SceneTemplates sceneTemplates) {
        this.properties = properties;
        this.userRepository = userRepository;
        this.membershipRepository = membershipRepository;
        this.projectRepository = projectRepository;
        this.documentRepository = documentRepository;
        this.revisionRepository = revisionRepository;
        this.characterRepository = characterRepository;
        this.worldRepository = worldRepository;
        this.sceneVersionRepository = sceneVersionRepository;
        this.levelRepository = levelRepository;
        this.narrativeRepository = narrativeRepository;
        this.questRepository = questRepository;
        this.testCaseRepository = testCaseRepository;
        this.buildRepository = buildRepository;
        this.releaseRepository = releaseRepository;
        this.assetRepository = assetRepository;
        this.assetVersionRepository = assetVersionRepository;
        this.dependencyRepository = dependencyRepository;
        this.metricRepository = metricRepository;
        this.passwordEncoder = passwordEncoder;
        this.sceneTemplates = sceneTemplates;
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        if (!properties.getSeed().isEnabled() || userRepository.count() > 0) {
            return;
        }
        log.info("Seeding GAMEVERSE STUDIO AI demo dataset (labelled sample and synthetic data)");
        User admin = user("admin", properties.getSeed().getAdminEmail(), "Studio Administrator",
                "Platform Owner", "#8b5cf6", properties.getSeed().getAdminPassword(), "ROLE_ADMIN");
        User designer = user("lina.designer", "lina@gameverse.studio", "Lina Voss", "Lead Game Designer",
                "#22d3ee", properties.getSeed().getDemoPassword(), "ROLE_DESIGNER");
        User developer = user("kai.developer", "kai@gameverse.studio", "Kai Mercer", "Gameplay Engineer",
                "#34d399", properties.getSeed().getDemoPassword(), "ROLE_DEVELOPER");
        User artist = user("mira.artist", "mira@gameverse.studio", "Mira Sol", "3D Artist",
                "#f472b6", properties.getSeed().getDemoPassword(), "ROLE_ARTIST");
        User tester = user("otto.tester", "otto@gameverse.studio", "Otto Rhee", "QA Engineer",
                "#f59e0b", properties.getSeed().getDemoPassword(), "ROLE_TESTER");
        User manager = user("sara.manager", "sara@gameverse.studio", "Sara Nair", "Production Manager",
                "#60a5fa", properties.getSeed().getDemoPassword(), "ROLE_MANAGER");

        GameProject project = new GameProject();
        project.setName("Aetherion Chronicles");
        project.setSlug("aetherion-chronicles");
        project.setGenre("Action RPG");
        project.setPlatforms("PC, PlayStation 5, Xbox Series X|S");
        project.setSummary("A cinematic action RPG about memory, floating islands and a shattered crown. "
                + "This is seeded demo content for the GAMEVERSE STUDIO AI workspace.");
        project.setStatus(Enums.ProjectStatus.PRODUCTION);
        project.setAccentColor("#7c5cff");
        project.setTargetEngine("Unreal Engine 5 (external build pipeline)");
        project.setCreatedBy(admin);
        project = projectRepository.save(project);

        membership(project, admin, Enums.ProjectRole.OWNER);
        membership(project, manager, Enums.ProjectRole.MANAGER);
        membership(project, designer, Enums.ProjectRole.DESIGNER);
        membership(project, developer, Enums.ProjectRole.DEVELOPER);
        membership(project, artist, Enums.ProjectRole.ARTIST);
        membership(project, tester, Enums.ProjectRole.TESTER);

        GameDocument gdd = document(project, admin, Enums.DocumentType.DESIGN_DOC, "Aetherion Game Design Document",
                "Aetherion Chronicles is a third-person action RPG set across drifting memory-islands. "
                        + "Core pillars: aerial traversal, memory-forging combat, and faction-driven storytelling. "
                        + "The player restores the Shattered Crown by recovering memory shards from six biomes. "
                        + "Combat mixes melee combos with time-slow memory echoes. Progression is ability-gated. "
                        + "Target session length: 25-40 minutes. Monetisation: premium single-player.",
                "Action RPG pillars: aerial traversal, memory-forging combat, faction storytelling.");
        revision(gdd, designer);
        GameDocument lore = document(project, designer, Enums.DocumentType.LORE, "The Shattered Crown Lore Codex",
                "Long before the Skyfall, the Aetherion Crown bound the floating islands to a single memory lattice. "
                        + "When the Crown shattered, each shard stored a fragment of the world's memory. "
                        + "The Obsidian Choir seeks to reforge the Crown by erasing dissent from memory itself. "
                        + "Islanders called Luminari guard the shards while the Hollow Court trades in stolen recollections.",
                "Crown shards hold world memories; Obsidian Choir wants to erase dissent.");
        revision(lore, designer);
        GameDocument tech = document(project, developer, Enums.DocumentType.TECH_DOC, "Aerial Traversal Technical Spec",
                "Traversal uses a stamina-driven glide with vortex updrafts. Streaming is zone-based with 2 km tiles. "
                        + "The build pipeline is external: engine builds are produced by the studio CI and only metadata "
                        + "is registered here. Artifact URLs point to studio-controlled storage.",
                "Glide traversal, zone streaming, external CI metadata only.");
        revision(tech, developer);

        GameCharacter lyra = character(project, "Lyra Veyn", "Protagonist", "Memory Warden",
                "A courier who inherits a crown shard and the memories inside it.",
                "Silver-white hair, fractured-glass gauntlet, deep indigo coat.",
                "Quietly stubborn, protective, haunted by borrowed memories.",
                "Measured, evocative, occasionally wry.", "protagonist,warden,playable", 82, "#7c5cff");
        GameCharacter kael = character(project, "Kael Orin", "Antagonist", "Choir Enforcer",
                "An enforcer of the Obsidian Choir who believes forgetting is mercy.",
                "Black lacquer armour with a choir-mask that reflects stolen memories.",
                "Calm, absolutist, eerily courteous.",
                "Soft-spoken, precise, unsettling imagery.", "antagonist,choir", 35, "#f472b6");
        GameCharacter nima = character(project, "Nima Sol", "Ally", "Vortex Navigator",
                "A navigator who charts the drifting islands and sells safe passage.",
                "Wind-worn flight leathers, brass compass array, sun-bleached scarf.",
                "Pragmatic, warm, allergic to authority.",
                "Fast, playful, nautical slang.", "ally,navigator", 68, "#22d3ee");

        GameWorld sky = world(project, "Skyfall Reach", "Floating archipelago",
                "A chain of drifting islands above a luminous cloud sea.",
                "Skyfall Reach was the first island to break free when the Crown shattered. Its ruins still hum with memory static.",
                "#0ea5e9");
        GameWorld obsidian = world(project, "Obsidian Choir Bastion", "Volcanic fortress",
                "A basalt citadel suspended by memory chains over a caldera.",
                "The Choir records confessions in molten glass and feeds dissent to the caldera.",
                "#f472b6");

        GameLevel l1 = level(project, sky, "The Drifting Causeway", "L01_CAUSEWAY",
                "Open-air traversal slice with updraft rings and a ruined beacon.", Enums.LevelDifficulty.NORMAL,
                "[{\"id\":\"obj-1\",\"title\":\"Reach the Beacon\",\"type\":\"main\",\"description\":\"Traverse the causeway and restore the beacon.\"},{\"id\":\"obj-2\",\"title\":\"Recover 3 memory shards\",\"type\":\"optional\",\"description\":\"Find shards hidden in updraft pockets.\"}]",
                "[{\"id\":\"spawn-player\",\"name\":\"Player Start\",\"position\":[0,1.2,14],\"team\":\"player\"},{\"id\":\"spawn-enemy-1\",\"name\":\"Choir Patrol\",\"position\":[-6,2,0],\"team\":\"enemy\"}]",
                "[{\"id\":\"cp-1\",\"name\":\"Causeway Gate\",\"position\":[0,1,6],\"order\":1},{\"id\":\"cp-2\",\"name\":\"Beacon Steps\",\"position\":[4,3,-2],\"order\":2}]",
                "L00_TUTORIAL", "Playtest note (seed): traversal feels good, updraft readability needs work.");
        GameLevel l2 = level(project, obsidian, "Caldera of Whispers", "L02_CALDERA",
                "Interior stealth-action level inside the Choir bastion.", Enums.LevelDifficulty.HARD,
                "[{\"id\":\"obj-1\",\"title\":\"Infiltrate the Choir Vault\",\"type\":\"main\",\"description\":\"Avoid memory sentinels and reach the vault.\"},{\"id\":\"obj-2\",\"title\":\"Free the Confessors\",\"type\":\"side\",\"description\":\"Optional rescue of three confessors.\"}]",
                "[{\"id\":\"spawn-player\",\"name\":\"Docks\",\"position\":[0,1,-18],\"team\":\"player\"}]",
                "[{\"id\":\"cp-1\",\"name\":\"Vault Door\",\"position\":[0,2,-4],\"order\":1}]",
                "L01_CAUSEWAY", "Seed note: stealth routes are still being iterated.");

        NarrativeRecord story = narrative(project, null, Enums.NarrativeKind.STORYLINE, "Act I: The Borrowed Memory",
                "Lyra receives a crown shard that carries a memory she never lived. The memory points to the Skyfall Reach beacon, "
                        + "where the Obsidian Choir has begun harvesting dissent.", Enums.NarrativeStatus.IN_REVIEW, designer);
        narrative(project, lyra, Enums.NarrativeKind.DIALOGUE, "Lyra - Beacon Awakening",
                "LYRA: This memory is not mine. It is warm, like a kitchen I have never stood in.\\n"
                        + "NIMA: Then someone wanted you to feel it. That is how the Choir hunts.", Enums.NarrativeStatus.DRAFT, designer);
        narrative(project, kael, Enums.NarrativeKind.DIALOGUE, "Kael - The Mercy of Forgetting",
                "KAEL: You carry their grief like a stolen coat. Give it back, and you will finally be light.",
                Enums.NarrativeStatus.DRAFT, designer);

        quest(project, l1, "Restore the Beacon", "Climb the causeway, activate the beacon, survive the Choir patrol.",
                "[{\"id\":\"q1\",\"text\":\"Reach the beacon\"},{\"id\":\"q2\",\"text\":\"Defeat the patrol\"}]",
                "300 Aether Dust, Beacon Sigil", Enums.QuestStatus.IN_REVIEW, story.getId());
        quest(project, l2, "Whispers in the Vault", "Find the confession vault beneath the caldera.",
                "[{\"id\":\"q1\",\"text\":\"Enter the bastion\"},{\"id\":\"q2\",\"text\":\"Reach the vault door\"}]",
                "Choir Cipher, 1 Skill Point", Enums.QuestStatus.DRAFT, null);

        testCase(project, "Aerial glide conserves momentum", Enums.TestCategory.FUNCTIONAL, Enums.TestPriority.HIGH,
                "[{\"step\":1,\"action\":\"Launch QA build and enter L01_CAUSEWAY\",\"expected\":\"Level loads\"},{\"step\":2,\"action\":\"Glide from the highest updraft\",\"expected\":\"Momentum carries for at least 8 seconds\"}]",
                "Glide maintains momentum and stamina depletes predictably.");
        testCase(project, "Beacon activation persists after reload", Enums.TestCategory.REGRESSION, Enums.TestPriority.CRITICAL,
                "[{\"step\":1,\"action\":\"Activate the beacon\",\"expected\":\"Beacon lights\"},{\"step\":2,\"action\":\"Reload checkpoint\",\"expected\":\"Beacon remains active\"}]",
                "Beacon state persists through checkpoint reload.");
        testCase(project, "Matchmaking queue stays under 90 seconds", Enums.TestCategory.MULTIPLAYER, Enums.TestPriority.MEDIUM,
                "[{\"step\":1,\"action\":\"Queue with two clients\",\"expected\":\"Queue forms\"},{\"step\":2,\"action\":\"Measure queue time\",\"expected\":\"Under 90s in test region\"}]",
                "Matchmaking completes promptly in a controlled two-client test.");

        BuildRecord build = new BuildRecord();
        build.setProject(project);
        build.setVersion("0.9.4");
        build.setChannel(Enums.BuildChannel.QA);
        build.setPlatform("Windows");
        build.setStatus(Enums.BuildStatus.READY);
        build.setArtifactUrl("s3://gameverse-demo-artifacts/aetherion/0.9.4/aetherion-win64.zip");
        build.setCommitHash("seed-demo-0.9.4");
        build.setBuildSystem("external-adapter");
        build.setNotes("Seeded demo build metadata. The artifact is an external storage reference; this platform does not compile games.");
        build.setCreatedBy("nova.ci");
        build = buildRepository.save(build);

        ReleaseRecord release = new ReleaseRecord();
        release.setProject(project);
        release.setBuild(build);
        release.setVersion("0.9.4");
        release.setChannel(Enums.BuildChannel.QA);
        release.setStatus(Enums.ReleaseStatus.DRAFT);
        release.setReleaseNotes("QA candidate: causeway traversal, beacon restoration, caldera blockout. Seeded demo notes.");
        release.setRollbackNotes("Rollback: redeploy the previous QA build 0.9.3 artifact from studio storage and invalidate CDN cache.");
        release = releaseRepository.save(release);

        seedAssets(project, admin);
        seedSyntheticTelemetry(project);

        log.info("Demo seed complete. Admin login: {} / {}",
                properties.getSeed().getAdminEmail(), properties.getSeed().getAdminPassword());
        log.info("Demo project id={} slug={}", project.getId(), project.getSlug());
    }

    private void seedAssets(GameProject project, User admin) throws Exception {
        Path root = Paths.get(properties.getStorage().getDir()).toAbsolutePath().normalize();
        Path dir = root.resolve("seed");
        Files.createDirectories(dir);
        String keyArt = "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"960\" height=\"540\" viewBox=\"0 0 960 540\">"
                + "<defs><linearGradient id=\"g\" x1=\"0\" y1=\"0\" x2=\"1\" y2=\"1\">"
                + "<stop offset=\"0\" stop-color=\"#0b1026\"/><stop offset=\"0.5\" stop-color=\"#3b1d78\"/>"
                + "<stop offset=\"1\" stop-color=\"#0ea5e9\"/></linearGradient></defs>"
                + "<rect width=\"960\" height=\"540\" fill=\"url(#g)\"/>"
                + "<circle cx=\"760\" cy=\"120\" r=\"70\" fill=\"#7c5cff\" opacity=\"0.65\"/>"
                + "<path d=\"M0 400 L220 250 L400 380 L640 210 L960 420 L960 540 L0 540 Z\" fill=\"#050816\" opacity=\"0.85\"/>"
                + "<text x=\"48\" y=\"120\" fill=\"#e2e8ff\" font-family=\"Segoe UI, sans-serif\" font-size=\"46\" font-weight=\"700\">AETHERION</text>"
                + "<text x=\"48\" y=\"166\" fill=\"#93c5fd\" font-family=\"Segoe UI, sans-serif\" font-size=\"20\">DEMO KEY ART — SEEDED SVG PLACEHOLDER</text>"
                + "</svg>";
        Files.writeString(dir.resolve("aetherion-keyart.svg"), keyArt, StandardCharsets.UTF_8);
        String manifest = "{\"animation\":\"demo-glide-set\",\"fps\":30,\"clips\":[\"glide_start\",\"glide_loop\",\"glide_land\"],"
                + "\"note\":\"Seeded demo animation manifest. Replace with real exported clips.\"}";
        Files.writeString(dir.resolve("glide-animation-manifest.json"), manifest, StandardCharsets.UTF_8);

        SceneAsset art = asset(project, "Aetherion Key Art (demo seed)", Enums.AssetType.TEXTURE,
                "Seeded demo SVG key art used to exercise preview and approval workflows.",
                "cover,marketing,demo", "seed/aetherion-keyart.svg", "image/svg+xml",
                keyArt.getBytes(StandardCharsets.UTF_8).length, Enums.AssetStatus.APPROVED, admin);
        SceneAsset animation = asset(project, "Glide Animation Manifest (demo seed)", Enums.AssetType.ANIMATION,
                "Seeded demo JSON describing animation clips. Contains no exported rig data.",
                "animation,glide,demo", "seed/glide-animation-manifest.json", "application/json",
                manifest.getBytes(StandardCharsets.UTF_8).length, Enums.AssetStatus.IN_REVIEW, admin);

        AssetDependency dependency = new AssetDependency();
        dependency.setAsset(animation);
        dependency.setDependsOnAsset(art);
        dependency.setKind(Enums.DependencyKind.MATERIAL);
        dependency.setNotes("Demo dependency: animation review references key art.");
        dependencyRepository.save(dependency);
    }

    private void seedSyntheticTelemetry(GameProject project) {
        Random random = new Random(20260501L);
        Instant start = Instant.now().minus(24, ChronoUnit.HOURS);
        for (int i = 0; i < 24; i++) {
            MultiplayerMetric metric = new MultiplayerMetric();
            metric.setProject(project);
            metric.setCapturedAt(start.plus(i, ChronoUnit.HOURS));
            metric.setSource(Enums.MetricSource.SYNTHETIC);
            int concurrent = 160 + random.nextInt(340);
            metric.setConcurrentPlayers(concurrent);
            metric.setActiveSessions(concurrent / 2 + random.nextInt(50));
            double latency = 30 + random.nextDouble() * 42;
            metric.setAvgLatencyMs(Math.round(latency * 100.0) / 100.0);
            metric.setP95LatencyMs(Math.round(latency * 1.7 * 100.0) / 100.0);
            metric.setServerHealth(random.nextInt(10) == 0 ? Enums.ServerHealth.DEGRADED : Enums.ServerHealth.HEALTHY);
            metric.setMatchmakingAvgMs(Math.round((45 + random.nextDouble() * 60) * 100.0) / 100.0);
            metric.setErrorRate(Math.round(random.nextDouble() * 1.8 * 10000.0) / 10000.0);
            metric.setIncidents(random.nextInt(4) == 0 ? 1 : 0);
            metricRepository.save(metric);
        }
    }

    private User user(String username, String email, String displayName, String title, String color,
                      String password, String role) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setDisplayName(displayName);
        user.setTitle(title);
        user.setAvatarColor(color);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.getRoles().add(role);
        user.setEnabled(true);
        return userRepository.save(user);
    }

    private void membership(GameProject project, User user, Enums.ProjectRole role) {
        ProjectMembership membership = new ProjectMembership();
        membership.setProject(project);
        membership.setUser(user);
        membership.setRole(role);
        membershipRepository.save(membership);
    }

    private GameDocument document(GameProject project, User author, Enums.DocumentType type, String title,
                                  String content, String summary) {
        GameDocument document = new GameDocument();
        document.setProject(project);
        document.setType(type);
        document.setTitle(title);
        document.setContent(content);
        document.setSummary(summary);
        document.setRevision(1);
        document.setCreatedBy(author);
        return documentRepository.save(document);
    }

    private void revision(GameDocument document, User editor) {
        DocumentRevision revision = new DocumentRevision();
        revision.setDocument(document);
        revision.setRevision(document.getRevision());
        revision.setTitle(document.getTitle());
        revision.setContent(document.getContent());
        revision.setSummary(document.getSummary());
        revision.setEditedBy(editor.getUsername());
        revisionRepository.save(revision);
    }

    private GameCharacter character(GameProject project, String name, String role, String archetype,
                                    String biography, String appearance, String personality, String dialogueStyle,
                                    String tags, int affinity, String color) {
        GameCharacter character = new GameCharacter();
        character.setProject(project);
        character.setName(name);
        character.setRole(role);
        character.setArchetype(archetype);
        character.setBiography(biography);
        character.setAppearance(appearance);
        character.setPersonality(personality);
        character.setDialogueStyle(dialogueStyle);
        character.setTags(tags);
        character.setAffinity(affinity);
        character.setAccentColor(color);
        return characterRepository.save(character);
    }

    private GameWorld world(GameProject project, String name, String biome, String description, String lore,
                            String color) {
        GameWorld world = new GameWorld();
        world.setProject(project);
        world.setName(name);
        world.setBiome(biome);
        world.setDescription(description);
        world.setLore(lore);
        world.setGravity(9.81);
        world.setDaylightCycle(true);
        world.setThumbnailColor(color);
        world.setSceneJson(sceneTemplates.defaultScene(name, biome, color));
        world.setCurrentSceneVersion(1);
        world = worldRepository.save(world);

        SceneVersion version = new SceneVersion();
        version.setWorld(world);
        version.setVersionNumber(1);
        version.setSceneJson(world.getSceneJson());
        version.setLabel("Initial template");
        version.setCreatedBy("system");
        sceneVersionRepository.save(version);
        return world;
    }

    private GameLevel level(GameProject project, GameWorld world, String name, String code, String environment,
                            Enums.LevelDifficulty difficulty, String objectives, String spawns, String checkpoints,
                            String dependencies, String playtestSummary) {
        GameLevel level = new GameLevel();
        level.setProject(project);
        level.setWorld(world);
        level.setName(name);
        level.setCode(code);
        level.setEnvironment(environment);
        level.setDifficulty(difficulty);
        level.setObjectivesJson(objectives);
        level.setSpawnPointsJson(spawns);
        level.setCheckpointsJson(checkpoints);
        level.setDependencies(dependencies);
        level.setPlaytestSummary(playtestSummary);
        level.setApprovalStatus(Enums.ApprovalStatus.IN_REVIEW);
        level.setVersion(1);
        return levelRepository.save(level);
    }

    private NarrativeRecord narrative(GameProject project, GameCharacter character, Enums.NarrativeKind kind,
                                      String title, String content, Enums.NarrativeStatus status, User author) {
        NarrativeRecord record = new NarrativeRecord();
        record.setProject(project);
        record.setCharacter(character);
        record.setKind(kind);
        record.setTitle(title);
        record.setContent(content);
        record.setStatus(status);
        record.setCreatedBy(author.getUsername());
        return narrativeRepository.save(record);
    }

    private void quest(GameProject project, GameLevel level, String title, String description, String objectives,
                       String rewards, Enums.QuestStatus status, Long narrativeId) {
        Quest quest = new Quest();
        quest.setProject(project);
        quest.setLevel(level);
        quest.setTitle(title);
        quest.setDescription(description);
        quest.setObjectivesJson(objectives);
        quest.setRewards(rewards);
        quest.setStatus(status);
        quest.setNarrativeRecordId(narrativeId);
        questRepository.save(quest);
    }

    private void testCase(GameProject project, String name, Enums.TestCategory category, Enums.TestPriority priority,
                          String steps, String expected) {
        TestCase testCase = new TestCase();
        testCase.setProject(project);
        testCase.setName(name);
        testCase.setCategory(category);
        testCase.setPriority(priority);
        testCase.setStepsJson(steps);
        testCase.setExpectedResult(expected);
        testCase.setAutomated(false);
        testCaseRepository.save(testCase);
    }

    private SceneAsset asset(GameProject project, String name, Enums.AssetType type, String description, String tags,
                             String relativePath, String mime, long size, Enums.AssetStatus status, User approver)
            throws Exception {
        SceneAsset asset = new SceneAsset();
        asset.setProject(project);
        asset.setName(name);
        asset.setType(type);
        asset.setDescription(description);
        asset.setTags(tags);
        asset.setStoragePath(relativePath);
        asset.setMimeType(mime);
        asset.setFileSize(size);
        asset.setStatus(status);
        asset.setCurrentVersion(1);
        if (status == Enums.AssetStatus.APPROVED) {
            asset.setApprovedBy(approver.getUsername());
            asset.setApprovalNotes("Seeded demo approval");
        }
        asset = assetRepository.save(asset);

        Path file = Paths.get(properties.getStorage().getDir()).toAbsolutePath().normalize().resolve(relativePath);
        byte[] bytes = Files.readAllBytes(file);
        String checksum = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        AssetVersion version = new AssetVersion();
        version.setAsset(asset);
        version.setVersionNumber(1);
        version.setStoragePath(relativePath);
        version.setMimeType(mime);
        version.setFileSize(size);
        version.setNotes("Seeded demo asset");
        version.setChecksum(checksum);
        version.setCreatedBy("system");
        assetVersionRepository.save(version);
        return asset;
    }
}
