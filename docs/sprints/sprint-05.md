# Sprint 05: E5 Pathfinding and performance

Status: in progress.

| Id | Item | State |
| --- | --- | --- |
| **5.1** | **Villagers cross a large village reliably** | Done |
| 5.1a | Region graph per 16x16x16 section and A* over it (unit tested), rebuilt on block and chunk changes | Done |
| 5.1b | Villagers walk long routes leg by leg; debug layer `paths`; GameTest and live check over 55 blocks | Done |
| **5.2** | **The server stays fast with many villagers** | To do |
| **5.3** | **Worn paths form and give a speed bonus** | To do |

## Decisions
- Routes longer than 20 blocks follow the region graph; the legs and short walks use vanilla path finding.
- The graph knows walking, single steps up and down and wooden doors. Ladders, water, trapdoors and fence gates that are shut are not routes.
- At most 4 route searches a tick.
- Sections are flood filled instead of keeping separate portal nodes for doors and stairs, as docs/pathfinding.md sketched: a door is simply a walkable cell.

## Blockers
None.
