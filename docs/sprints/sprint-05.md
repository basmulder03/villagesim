# Sprint 05: E5 Pathfinding and performance

Status: done.

| Id | Item | State |
| --- | --- | --- |
| **5.1** | **Villagers cross a large village reliably** | Done |
| 5.1a | Region graph per 16x16x16 section and A* over it (unit tested), rebuilt on block and chunk changes | Done |
| 5.1b | Villagers walk long routes leg by leg; debug layer `paths`; GameTest and live check over 55 blocks | Done |
| **5.2** | **The server stays fast with many villagers** | Done |
| 5.2a | Load test (tools/load_test.py), profile, claim lookup fixed | Done |
| **5.3** | **Worn paths form and give a speed bonus** | Done |
| 5.3a | Step counting, daily wearing and recovery, speed bonus, config, debug layer `wear`, unit test and GameTest | Done |

## Decisions
- Routes longer than 20 blocks follow the region graph; the legs and short walks use vanilla path finding.
- The graph knows walking, single steps up and down and wooden doors. Ladders, water, trapdoors and fence gates that are shut are not routes.
- At most 4 route searches a tick.
- Sections are flood filled instead of keeping separate portal nodes for doors and stairs, as docs/pathfinding.md sketched: a door is simply a walkable cell.

- Measured on 2027-01-01 (26.3, this machine): 500 villagers with all jobs in one village, 12.6 ms per tick for the whole server against 1.3 ms empty, of which the mod's own code is about 2 ms (14% of server-thread samples). The target of under 10 ms for the mod is met, so flow fields, background search and level of detail are not built. Measure again when villages have hundreds of buildings or many hungry villagers: the village's villager list is gathered on every such search.

- Grass wears to coarse dirt (12 steps a day) and then to a dirt path (48); traffic counts half each following day. Only grass the mod wore is ever changed back, and only in claims. Paths walk 10% and 20% faster.
- Not yet: footprints on sand, snow and forest floor (need new blocks and art), paving, and villagers preferring paths in path finding.

## Blockers
None.
