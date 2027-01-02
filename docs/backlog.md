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

**Definition of done:** acceptance criteria met, tests pass on every target version, works on a dedicated server, survives save and reload, no new tick-time regression, docs and sprint file updated, new entity actions animated, new systems visible in the debug view.

## Release 1: stories and tasks

### E1 Foundation and pipeline

- [x] **1.1 As a developer, I can build jars for 1.21.1 and 26.3 from one codebase.**
  - Set up Gradle, NeoForge and Stonecutter
  - Add version-specific source handling and run configurations
- [x] **1.2 As a developer, every pull request is checked automatically.**
  - CI build matrix, unit tests, GameTest run, jar artifacts
- [x] **1.3 As a developer, village data survives restarts and upgrades.**
  - Per-village saved data with a schema version and migrations
- [x] **1.4 As a developer, I can see what the mod is doing.**
  - Debug layers per player, server-sent shapes drawn on the client; every later system adds its layer

### E2 Villagers and village claim

- [x] **2.1 As a player, I only meet mod villagers.**
  - Custom villager entity, convert natural and cured villagers, keep vanilla villages
- [x] **2.2 As a player, villagers have two separate arms and hold items.**
  - Model, renderer, male and female textures, thorough animations for every action
- [x] **2.3 As a player, I can found a village with a town hall.**
  - Town hall block, starting claim, automatic expansion
- [x] **2.4 As a server owner, villages have owners and members.**
  - Permissions, multiple villages per player

### E3 Buildings and jobs

- [x] **3.1 As a player, I can mark a room with a structure token.**
  - The token hangs flat on a wall beside a door (no item frame); the room behind that door is checked
  - Room detection, requirement rules in data files, errors shown in red
  - Replaces the town hall block of 2.3: the town hall is registered with a token too
- [x] **3.2 As a player, I see that a building is recognised.**
  - Outline sweep, see-through walls, highlighted beds and work stations
- [x] **3.3 As a player, I can assign jobs with profession tokens.**
  - Job definitions in data files, work schedule, skill levels
- [x] **3.4 Farmer, lumberjack, cook, courier and guard do their work.**
  - One behaviour and one GameTest per job

### E4 Storage, requests and basic economy

- [x] **4.1 As a villager, I can request items and get them delivered.**
  - Central storage, request queue, sub-requests, player fallback
- [x] **4.2 As a villager, I earn a salary and buy what I need.**
  - Player and villager wallets, treasury, transaction log
- [x] **4.3 As a player, I can sell surplus and collect money.**
  - Travelling merchant, keep amounts, income tax, rent
- [x] **4.4 As a player, unpaid salaries have consequences.**
  - Arrears, slower work or strike per job, repayment

### E5 Pathfinding and performance

- [x] **5.1 Villagers cross a large village reliably.**
  - Region and portal graph, hierarchical A\*, local updates
- [x] **5.2 The server stays fast with many villagers.**
  - Time budget, caches, flow fields, background search, level of detail
  - Load test with 500 villagers, target under 10 ms per tick
- [x] **5.3 As a player, worn paths form and give a speed bonus.**
  - Traffic counters, wear stages, recovery, config switch

### E6 Builder and miner

- [x] **6.1 As a player, I can order a building or upgrade.**
  - Blueprint format with levels, material requests, step-by-step placing
- [x] **6.2 As a player, my miner digs a safe mine.**
  - Staircase and branches, supports, torches, lava and water handling

## Release 4, epic E10: life and education

- [x] **10.1 As a player, villagers have children, grow up and grow old.**
- [x] **10.2 As a player, a death is mourned and remembered.** Names, graves in a cemetery, slower work for family, a priest who shortens it.
- [x] **10.3 As a player, education opens jobs.** School and teacher, university and professor, library and librarian.
- [x] **10.4 As a player, an apprentice learns from a master.** Working beside one raises skill faster.

## Release 5, epic E11: progression and presentation

- [x] **11.1 As an owner, my village earns skill points for milestones and spends them on perks.**
- [x] **11.2 As an owner, I can see my village on a map, drawn by a cartographer.**
- [ ] **11.3 As a builder, I have decorative and functional blocks: notice board, ledger and more.**

## Release 6, epic E9: community buildings (local only until the owner publishes it)

- [x] **9.1 As a builder, I upload a building made with structure blocks and review it in a local web app.**
- [x] **9.2 As an owner, my mod fetches approved buildings and keeps them for offline use.**
- [ ] **9.3 Publishing: accounts, reviewer role, limits, HTTPS, backups.** Waits for the owner.

## Release 7, epic E12: advanced content

- [x] **12.1 As an owner, graduates of a university enchant my gear.**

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

