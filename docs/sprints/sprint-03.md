# Sprint 03: E3 Buildings and jobs

Status: in progress.

| Id | Item | State |
| --- | --- | --- |
| **3.1** | **I can mark a room with a structure token** | Done |
| 3.1a | Wall token beside a door: town hall, home, storage | Done |
| 3.1b | Room detection and requirements from data files, errors in red | Done |
| 3.1c | Buildings saved with the village (schema 3), claim grows over them, debug layer `buildings` | Done |
| **3.2** | **I see that a building is recognised** | Done |
| 3.2a | Outline sweep through walls, required blocks highlighted, both versions | Done |
| **3.3** | **I can assign jobs with profession tokens** | To do |
| **3.4** | **Farmer, lumberjack, cook, courier and guard do their work** | To do |

## Decisions
- Owner: tokens hang on a wall beside a door instead of in an item frame, and the room is then checked.
- The token may hang inside or outside. Its own side of the door is tried first, then the other side.
- Walls, floor and roof are full blocks, doors, trapdoors, stairs, slabs, fences, walls and panes. Furniture is part of the room. The room must be closed and at most `maxRoomSize` cells (config, 4096).
- Town hall: 16 floor blocks, a light, a lectern, a chest. Home: 6 floor blocks, a light, a bed. Storage: 9 floor blocks, a light, 4 chests. All in `data/villagesim/building`.
- A valid town hall token founds the village or moves its center. Other tokens need a village that claims or borders them; visitors cannot add or take tokens.
- One recorded building is looked at again each second; right-click checks at once.
- A home needs one bed for now; "a bed per resident" follows when villagers get homes.
- The effect plays for the player who hangs or checks a token, and for players within 48 blocks when a room starts to qualify. It lasts five seconds.
- `/villagesim building check` (operator) checks the nearest token, like right-clicking it.

## Blockers
None.
