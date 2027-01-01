# Sprint 06: E6 Construction and the mine

Status: in progress.

| Id | Item | State |
| --- | --- | --- |
| **6.1** | **A builder constructs and upgrades buildings** | Done |
| 6.1a | Builder job and token, blueprints (`data/villagesim/blueprint`), sites saved with the village (schema 6) | Done |
| 6.1b | `village build <blueprint>` and `village upgrade`, material list in `village requests`, block by block from storage, debug layer `build`; GameTest and live check | Done |
| **6.2** | **A miner digs a safe mine** | To do |

## Decisions
- Blueprints are own designs written as layers of characters: `house` (2 levels) and `storehouse`.
- A site is ordered two blocks ahead of the player, door facing them, and must lie inside the claim.
- The builder only replaces air, plants and blocks of the level below. Anything else stays and that cell is skipped.
- What the builder replaces drops on the ground, where the courier collects it.
- The finished building still needs its token hung beside the door.
- Builders earn 12 and stop while their salary is unpaid.

## Blockers
None.
