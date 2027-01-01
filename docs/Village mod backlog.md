# Village mod backlog

Dec 31, 2026 · @Bas Mulder

## Releases and epics

Release 1 (R1) is a small but complete village: farmer, lumberjack, miner, cook, builder, courier and guard, plus a travelling merchant, income tax and rent. Everything else comes in later releases.

| Epic | Name | Release |
| --- | --- | --- |
| E1 | Foundation and pipeline | R1 |
| E2 | Villagers and village claim | R1 |
| E3 | Buildings and jobs | R1 |
| E4 | Storage, requests and basic economy | R1 |
| E5 | Pathfinding and performance | R1 |
| E6 | Builder and miner | R1 |
| E7 | Full economy and reputation | R2 |
| E8 | Unloaded villages and threats | R2 |
| E9 | Community buildings web app | R3 |
| E10 | Life and education | R4 |
| E11 | Player progression and presentation | R5 |
| E12 | Advanced jobs, dimensions and boats | R6 |

## Way of working

- **Board:** Backlog, Ready, In progress, Review, Done. Work in progress limit of 2.
- **Sprints:** no fixed length. A sprint finishes when its work is finished, and ends in a playable jar.
- **Git:** trunk-based, short feature branches, pull request per story.
- **CI:** every pull request builds all Minecraft versions and runs unit tests and GameTests.
- **Releases:** version tags publish the jars, with a changelog.

**Rules for all work**

- AI agents write all the code.
- Each sprint has a file, `docs/sprints/sprint-NN.md`, listing every story and task with its state: To do, In progress, Blocked or Done. The agent updates it as it works.
- Agents always read the current documentation for the target version. They do not rely on memory, because training data may be outdated.
- Follow Java best practices and Minecraft modding best practices.
- All entities are animated very thoroughly: walking, idling, working, carrying, eating, sleeping, talking, fighting and mourning.

**Definition of done:** acceptance criteria met, tests pass on every target version, works on a dedicated server, survives save and reload, no new tick-time regression, docs and sprint file updated, new entity actions animated.

## Release 1: stories and tasks

### E1 Foundation and pipeline

- [ ] **1.1 As a developer, I can build jars for 1.21.1 and 26.3 from one codebase.**
  - Set up Gradle, NeoForge and Stonecutter
  - Add version-specific source handling and run configurations
- [ ] **1.2 As a developer, every pull request is checked automatically.**
  - CI build matrix, unit tests, GameTest run, jar artifacts
- [ ] **1.3 As a developer, village data survives restarts and upgrades.**
  - Per-village saved data with a schema version and migrations

### E2 Villagers and village claim

- [ ] **2.1 As a player, I only meet mod villagers.**
  - Custom villager entity, convert natural and cured villagers, keep vanilla villages
- [ ] **2.2 As a player, villagers have two separate arms and hold items.**
  - Model, renderer, male and female textures, thorough animations for every action
- [ ] **2.3 As a player, I can found a village with a town hall.**
  - Town hall block, starting claim, automatic expansion
- [ ] **2.4 As a server owner, villages have owners and members.**
  - Permissions, multiple villages per player

### E3 Buildings and jobs

- [ ] **3.1 As a player, I can mark a room with a structure token.**
  - Room detection, requirement rules in data files, errors shown in red
- [ ] **3.2 As a player, I see that a building is recognised.**
  - Outline sweep, see-through walls, highlighted beds and work stations
- [ ] **3.3 As a player, I can assign jobs with profession tokens.**
  - Job definitions in data files, work schedule, skill levels
- [ ] **3.4 Farmer, lumberjack, cook, courier and guard do their work.**
  - One behaviour and one GameTest per job

### E4 Storage, requests and basic economy

- [ ] **4.1 As a villager, I can request items and get them delivered.**
  - Central storage, request queue, sub-requests, player fallback
- [ ] **4.2 As a villager, I earn a salary and buy what I need.**
  - Player and villager wallets, treasury, transaction log
- [ ] **4.3 As a player, I can sell surplus and collect money.**
  - Travelling merchant, keep amounts, income tax, rent
- [ ] **4.4 As a player, unpaid salaries have consequences.**
  - Arrears, slower work or strike per job, repayment

### E5 Pathfinding and performance

- [ ] **5.1 Villagers cross a large village reliably.**
  - Region and portal graph, hierarchical A\*, local updates
- [ ] **5.2 The server stays fast with many villagers.**
  - Time budget, caches, flow fields, background search, level of detail
  - Load test with 500 villagers, target under 10 ms per tick
- [ ] **5.3 As a player, worn paths form and give a speed bonus.**
  - Traffic counters, wear stages, recovery, config switch

### E6 Builder and miner

- [ ] **6.1 As a player, I can order a building or upgrade.**
  - Blueprint format with levels, material requests, step-by-step placing
- [ ] **6.2 As a player, my miner digs a safe mine.**
  - Staircase and branches, supports, torches, lava and water handling

## Later releases

Tasks are broken down when an epic is next up.

| Epic | Stories |
| --- | --- |
| E7 Full economy and reputation | Bank and player loans; sales tax and stall fees; market stalls, travelling market, caravans; price changes; villager-made items; reputation |
| E8 Unloaded villages and threats | History-based simulation; capped losses; raids; necromancer; pirates |
| E9 Community web app | Accounts; upload with levels; validation and review; manifest and mod sync; deployment, backups, monitoring |
| E10 Life and education | Children and ageing; apprenticeship; school, university, library; death, mourning, church, cemetery, priest |
| E11 Progression and presentation | Skill tree; advancements; village map; cartographer; decorative and functional items |
| E12 Advanced content | Magical, technical and explorer jobs; geologist; enchanted and masters’ books; expeditions to dimensions; boats |

## Prompt for the coding session

Before you start, export both tabs of the design doc and this backlog as Markdown. Put them in the repository as `docs/design.md`, `docs/pathfinding.md` and `docs/backlog.md`. The prompt covers E1 only, so you can review before continuing.

```text
You are implementing a Minecraft NeoForge mod: a village simulation that replaces
vanilla villagers, with jobs, a virtual economy, a request system and custom
pathfinding. AI agents write all of the code.

Read first: docs/design.md, docs/pathfinding.md, docs/backlog.md.

Scope of this session: sprint 1 = epic E1 (stories 1.1, 1.2, 1.3). Do not start E2.

Documentation:
- Before using any API, library or build tool, read its current documentation
  for the exact target version (NeoForge, Stonecutter, Gradle, Java, Minecraft).
- Do not trust memory: your training data may be outdated or wrong. If you
  cannot reach the documentation, say so and ask.
- Note the sources you relied on in the sprint file.

Constraints:
- One codebase for Minecraft 1.21.1 (Java 21) and 26.3 (Java 25), using
  Stonecutter. Make 1.21.1 work first, then port to 26.3.
- Follow Java best practices and Minecraft modding best practices: clear
  package structure, small classes, registries through deferred registers,
  events over mixins where possible, data generation, translatable text,
  no heavy work on the server tick.
- Server-authoritative and multiplayer-safe: no client-only classes in common
  code; must run on a dedicated server.
- Village data is per village, with a schema version and migrations.
- Jobs, building requirements and balance values belong in data or config files.
- All entities must be animated very thoroughly (from E2 on). Choose an
  animation approach that can support this.
- Write original code and assets. Do not copy from Sim-U-Kraft, MineColonies,
  TekTopia or Millenaire.

Sprint tracking:
- Create docs/sprints/sprint-01.md before coding. List every story and task with
  its state (To do, In progress, Blocked, Done), plus decisions and blockers.
- Update it every time a state changes, so a new session can continue from it.
- The sprint is finished only when all its stories and tasks are Done.

How to work:
1. Propose a short plan: project layout, package structure, mod id and name
   options, animation approach, and the main risks. Wait for my approval.
2. Implement one story per branch, in small commits.
3. Add unit tests and GameTests. Run builds and tests for both versions before
   marking a story Done.
4. Set up CI that builds and tests both versions.
5. Finish with: what works, how to run it, what is untested, and open decisions.

Ask me when a design choice is missing or two requirements conflict.

## Way of Working

You will run this project al la dark factory, to start the project you will create a different fiels containing agents and skills needed for the development of this project.
Agents that will use the best (while being token efficient) model for that task. You will also create a memory db with a librarian agent that will show what memory should be used for what task.

If a question is needed from me, skip that one and continue with the next task you are able to continue with.

If needed a look can be made at an earlier attempt for this project (that was less well planned out) for ideas or assets or stuff. The name of the folder is a placehold for the final project, a name has not yet been decided (use something generic for now).
```
