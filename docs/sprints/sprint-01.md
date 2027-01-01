# Sprint 01: E1 Foundation and pipeline

Status: waiting for approval of the plan below. No mod code yet.

## Stories and tasks

| Id | Item | State |
| --- | --- | --- |
| 0 | Preparation: docs export, agents, skills, memory, this file | Done |
| 0.1 | Plan approved by owner | Blocked |
| **1.1** | **One codebase builds 1.21.1 and 26.3 jars** | Blocked (0.1) |
| 1.1a | Verify Stonecutter settings, per-version properties, build tasks | To do |
| 1.1b | Gradle, NeoForge and Stonecutter setup; 1.21.1 builds | Blocked |
| 1.1c | Version-specific source handling and run configurations | Blocked |
| 1.1d | Port to 26.3; write commands into verify-versions skill | Blocked |
| **1.2** | **Every pull request is checked automatically** | Blocked (0.1, remote) |
| 1.2a | CI build matrix | Blocked |
| 1.2b | Unit tests | Blocked |
| 1.2c | GameTest run on both versions | Blocked |
| 1.2d | Jar artifacts | Blocked |
| **1.3** | **Village data survives restarts and upgrades** | Blocked (0.1) |
| 1.3a | Per-village saved data | Blocked |
| 1.3b | Schema version and migrations, with unit tests | Blocked |
| 1.3c | GameTest: save and reload on both versions | Blocked |

## Plan

**Layout.** One Gradle project; `src/` shared; `versions/1.21.1/` and `versions/26.3/` hold only per-version properties. Version differences use Stonecutter comments, kept inside a few adapter classes.

**Packages** (`io.github.basmulder03.<modid>`), created only when a story needs them:
root (mod class), `village` (domain, plain Java where possible), `village.data` (saved data, migrations), `registry`, `datagen`, `gametest`, `client`.

**Mod id and name** (placeholder): `villagesim` / "Village Sim" (recommended); `villagemod` / "Village Mod"; `hamlet` / "Hamlet".

**Animation** (used from E2): GeckoLib (recommended): exists for both versions, MIT, Blockbench workflow, layered controllers for separate arms. Cost: a required dependency, and its 4.x and 5.x APIs differ, so the renderer code is version-specific. Alternative: vanilla keyframe animations, with no dependency but hand-written animation code and a less certain 1.21.1 tool chain.

**Saved data.** One file per village, each with `schema_version`. Migrations are pure functions `CompoundTag -> CompoundTag` applied in order, shared by both versions; only the load/save shell differs. A newer-than-known version is refused without overwriting the file.

**CI.** GitHub Actions matrix over both versions.

## Main risks
1. Stonecutter usage is not yet verified from its docs.
2. NeoForge docs stop at 26.1; 26.3 APIs must be checked against decompiled sources.
3. GameTest registration differs completely between the versions, so tests need two thin registration layers over shared test bodies.
4. A dynamic per-village `SavedDataType` on 26.3 is unproven; fallback is one file with per-village entries.
5. No git remote, so CI cannot run yet.
6. ModDevGradle docs do not state 26.3 support (the earlier attempt did build with it).

## Decisions
- 2027-01-01: fresh start on `main`; `backup-main` is reference only.
- 2027-01-01: memory "db" is Markdown in `docs/memory/` with an index, so it is versioned and reviewable.
- 2027-01-01: the two original files in `docs/` stay untouched and uncommitted; the exports are the working copies.

## Blockers (questions for the owner)
1. Approve the plan? (blocks all of E1 coding)
2. Mod id and name: `villagesim` unless you say otherwise.
3. GeckoLib or vanilla animations?
4. May a GitHub repository be created for CI, private or public? Pushing is needed for 1.2 to be Done.

## Sources
See `docs/memory/toolchain.md` and `docs/memory/neoforge-differences.md`.
