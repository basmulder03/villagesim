# Sprint 08: E8 Unloaded villages and threats

Status: done.

| Id | Item | State |
| --- | --- | --- |
| **8.1** | **A village carries on while unloaded** | Done |
| **8.5** | **Profession tree, behaviour-list AI, real tools (owner request 2027-01-02)** | Done |
| **8.6** | **Style check before every commit (owner request 2027-01-02)** | Done |
| **8.7** | **Profession tokens as perfect circles (owner request 2027-01-02)** | Done |
| **8.2** | **Raids on loaded villages** | Done |
| **8.8** | **Wooden tools, a blacksmith, and arrows that are used up (owner request 2027-01-02)** | Done |
| **8.3** | **Capped losses to raids while unloaded** | Done |
| **8.4** | **Necromancer and pirates** | Done |

## Decisions
- 8.1: what villagers harvest, fell and dig is counted per day. Loading a village again makes up at most 7 days: that gathering into free chest space, 2 meals a villager from storage (cooking if there is a cook), salaries and rent, up to 100 blocks built and 60 dug a day from stored material (village schema 10). The merchant and market wait for the village to be loaded.

- 8.5: `JobType` is the tree (`knight` and `archer` under `guard`); a specialty token keeps the experience, another branch starts over. A job file states only what differs from its parent, including `activities` with priorities (eating is 50, fetching a tool 60).
- 8.5: tools come from storage by item tag, wear with use, and without one work takes twice as long. Durability stands in for tier: up to iron at first, diamond from level 3, all from level 6. Arrows are free until fletching exists; tool wear is not counted for gathering made up while unloaded; knights get armour points, not armour items.
- 8.6: Checkstyle (`config/checkstyle`) runs in `build` and in `.githooks/pre-commit` (`git config core.hooksPath .githooks`).
- 8.5: looks go to a target's eyes, not its feet; knights wear a scabbard and archers a quiver (`gear` in the job file).
- 8.7: profession tokens are one coin drawn by `gen_items.py` with a generated emblem.
- 8.2: on the night of every fifth day (`raids`, `raidEveryDays`) a loaded village of 3 or more villagers, not on peaceful, gets 2 to 12 zombies and skeletons from the edge of its claim (village schema 11). Guards go to raiders anywhere in the village; survivors leave at dawn. `/villagesim raid` starts one; debug layer `raids`. Amounts are first guesses for the owner. Not yet watched in a client.
- 8.8: villagers make wooden tools (and bows and arrows, at vanilla's string, flint and feather cost) from storage; a `blacksmith` forges stone, then iron (level 1), then diamond (level 3). Recipes are `data/villagesim/toolmaking`. Arrows are used up. This replaces "arrows are free" under 8.5.
- 8.3: on loading, each missed raid night is settled against the guards (2 raiders a guard, 3 a knight or archer, plus skill; 1 if unarmed). What gets through takes up to a tenth of the treasury a raid and at most one life an absence, never below 3 villagers.
- 8.4: every fourth raid is led by a necromancer (an evoker with 60 health who raises a zombie every 10 s, up to 8 around it). A village with water at its claim edge gets pirates (pillagers) every fourth raid, ashore beside that water. Boats wait for E12. `/villagesim raid necromancer|pirates` tries them.

## Blockers
- E9 (community web app): needs the owner to choose hosting and how players log in (own accounts, GitHub, Discord). Asked 2027-01-02.
