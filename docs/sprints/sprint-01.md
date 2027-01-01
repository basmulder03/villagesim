# Sprint 01: E1 Foundation and pipeline

Status: in progress (plan approved 2027-01-01).

## Stories and tasks

| Id | Item | State |
| --- | --- | --- |
| 0 | Preparation: docs export, agents, skills, memory, this file | Done |
| 0.1 | Plan approved by owner | Done |
| **1.1** | **One codebase builds 1.21.1 and 26.3 jars** | Done |
| 1.1a | Verify Stonecutter settings, per-version properties, build tasks | Done |
| 1.1b | Gradle, NeoForge and Stonecutter setup; 1.21.1 builds | Done |
| 1.1c | Version-specific source handling and run configurations | Done |
| 1.1d | Port to 26.3; write commands into verify-versions skill | Done |
| **1.2** | **Every pull request is checked automatically** | Blocked (needs a GitHub remote) |
| 1.2a | CI build matrix | Blocked |
| 1.2b | Unit tests | Blocked |
| 1.2c | GameTest run on both versions | Blocked |
| 1.2d | Jar artifacts | Blocked |
| **1.3** | **Village data survives restarts and upgrades** | Done |
| 1.3a | Per-village saved data | Done |
| 1.3b | Schema version and migrations, with unit tests | Done |
| 1.3c | GameTest: save and reload on both versions | Done |
| **1.4** | **As a developer, I can see what the mod is doing (added by owner)** | Done |
| 1.4a | Debug layers toggled per player by an operator command | Done |
| 1.4b | Server sends debug shapes (boxes, lines, labels); client draws them; both versions | Done |
| 1.4c | First layer: village data (bounds, schema version) | Done |

## Plan

**Layout.** One Gradle project; `src/` shared; `versions/1.21.1/` and `versions/26.3/` hold only per-version properties. Version differences use Stonecutter comments, kept inside a few adapter classes.

**Packages** (`io.github.basmulder03.<modid>`), created only when a story needs them:
root (mod class), `village` (domain, plain Java where possible), `village.data` (saved data, migrations), `registry`, `datagen`, `gametest`, `client`.

**Mod id and name** (placeholder): `villagesim` / "Village Sim" (recommended); `villagemod` / "Village Mod"; `hamlet` / "Hamlet".

**Animation** (used from E2): vanilla keyframe `AnimationDefinition` plus our own controller layer (state machine, blending, separate arm layers). No animation library.

**Saved data.** One file per village, each with `schema_version`. Migrations are pure functions `CompoundTag -> CompoundTag` applied in order, shared by both versions; only the load/save shell differs. A newer-than-known version is refused without overwriting the file.

**CI.** GitHub Actions matrix over both versions.

## Main risks
1. Resolved: Stonecutter verified from its source and a two-version build.
2. NeoForge docs stop at 26.1; 26.3 APIs must be checked against decompiled sources.
3. GameTest registration differs completely between the versions, so tests need two thin registration layers over shared test bodies.
4. Resolved: dynamic per-village `SavedDataType` works on 26.3 (restart check).
5. No git remote, so CI cannot run yet.
6. Resolved: ModDevGradle 2.0.152 builds 26.3.

## Decisions
- 2027-01-01 (after review): village files live in the world's root data folder and record their dimension, because the 26.3 world upgrade deletes the old Nether and End data folders. An unreadable index blocks changes instead of being overwritten.
- 2027-01-01: debug view: `/villagesim debug <layer>` toggles per player (operator); server collects shapes every 10 ticks only for layers someone switched on; the mod is required on the client.
- 2027-01-01: lang file is hand-written; data generation starts with the first generated content (E2).
- 2027-01-01: removing a village drops it from the index and keeps its file.
- 2027-01-01 (owner): no external dependencies in the mod; write our own where needed. JUnit is test-only.
- 2027-01-01 (owner): debug tools and visualisations from the first implementation on, pathfinding especially. Each later system ships its debug layer with it.
- 2027-01-01: mod id `villagesim` (placeholder).
- 2027-01-01: fresh start on `main`; `backup-main` is reference only.
- 2027-01-01: memory "db" is Markdown in `docs/memory/` with an index, so it is versioned and reviewable.
- 2027-01-01: the two original files in `docs/` stay untouched and uncommitted; the exports are the working copies.

## Blockers (questions for the owner)
The workflow `.github/workflows/build.yml` is written and its commands pass on a clean local clone; it has never run on GitHub.

1. May a GitHub repository be created for CI, private or public? Pushing is needed for 1.2 to be Done.

## Sources
- Action versions: GitHub releases API for actions/checkout (v7.0.1), setup-java (v6.3.0), upload-artifact (v7.0.2)
- API signatures: decompiled sources in versions/*/build/moddev/artifacts
- https://codeberg.org/stonecutter/stonecutter (README and test projects, commit 5908883)
See `docs/memory/toolchain.md` and `docs/memory/neoforge-differences.md`.

## Report (2027-01-01)

**Works, on 1.21.1 and 26.3:** one codebase, a jar per version; per-village saved data with schema versions, surviving restarts and the 1.21.1 to 26.3 world upgrade; `/villagesim village create|list|remove`; `/villagesim debug village` drawing boxes, lines and labels in the client.

**Run:** `./gradlew :<version>:runClient` or `runServer`; jars via `./gradlew build` in `versions/<version>/build/libs/`. Tests and checks: `.claude/skills/verify-versions/SKILL.md`.

**Untested:** the CI workflow on GitHub; a real (not dev-run) server install; more than one player; a client upgrade of a singleplayer world; the debug view at village counts beyond one.

**Known limits:** the debug layer decodes every village twice a second per watching player (fine for debugging; cache before E2 code reads villages each tick).
