# Sprint 02: E2 Villagers and village claim

Status: in progress. Owner (2027-01-01): "continue as far as you can, I will review afterwards", so design choices are made by the agent and listed under Decisions.

| Id | Item | State |
| --- | --- | --- |
| **2.1** | **I only meet mod villagers** | Done |
| 2.1a | Villager entity, attributes, simple behaviour | Done |
| 2.1b | Convert natural, spawned and cured villagers; vanilla villages stay | Done |
| **2.2** | **Villagers have two separate arms and hold items** | Done |
| 2.2a | Model and renderer for both versions, held items | Done |
| 2.2b | Male and female textures (generated, original) | Done |
| 2.2c | Animation controller: idle, walk, work, carry, eat, sleep, talk, fight, mourn | Done |
| **2.5** | **Villagers close their eyes asleep and wear mixed clothing pieces (added by owner)** | Done |
| 2.5a | Eyelids and blinking | Done |
| 2.5b | Layered wardrobe, random outfit saved per villager, themes in data files | Done |
| **2.6** | **Glasses and jewellery are 3D and fine-grained (added by owner)** | Done |
| 2.6a | 3D glasses, earrings, pendant, bracelet, watch, at half-pixel scale | Done |
| **2.3** | **I can found a village with a town hall** | Done |
| 2.3a | Town hall block, generated data | Done |
| 2.3b | Starting claim and expansion, no overlapping claims | Done |
| 2.3c | Schema 2 with a migration | Done |
| **2.4** | **Villages have owners and members** | Done |
| 2.4a | Owner, members, permissions, several villages per player | Done |

## Decisions
- Animation poses are computed by version-neutral code and blended by our own controller; each version's model only applies the angles. No AnimationDefinition, no library.

- Vanilla villagers are swapped on the tick after they appear (config `convertVanillaVillagers`). Their profession and trades are dropped, as the design replaces them. The wandering trader is left alone.
- Not carried over yet: zombies do not attack mod villagers and they cannot be zombified (threats are E8); children do not grow up (E10).
- 2.1 and 2.2 share one pull request: an entity without a renderer crashes clients.
- Looked at in the client on both versions: all actions, both sexes, a child. The walking cycle is only unit tested.

- Clothes are drawn as one pass per piece (up to six). If profiling shows it matters, combine them into one texture per outfit.
- Job themes (a smith's apron, a farmer's straw hat) arrive with jobs in E3 as further wardrobe files.
- Claim: `claimRadius` chunks (config, default 2, so 5x5) around the town hall; claims never overlap. A town hall placed inside your own village moves its center.
- Expansion over new buildings (`VillageService.expand`) is tested but has no caller until buildings exist (E3).
- Villages without an owner (made by command, or from schema 1) get one when someone places a town hall in them.
- Owners (and operators) can rename, manage members, and break the town hall; members can move it. No limit on villages per player. Protection covers players breaking the block, not explosions or pistons.
- Block data for both versions comes from `tools/gen_data.py`, not the game's data generators: 26.3 rewrote them, and one script keeps the two formats together.
- Not checked: `village member add|remove` with a second real player.

- 2027-01-01, owner: buildings are registered with tokens beside a door. The town hall block of 2.3a is replaced by a town hall token in sprint 3.

- 2.6: glasses and jewellery are pixel pictures in `tools/accessories.py`, extruded at quarter-pixel size into `accessories.json`. One model part per piece, shown while worn, coloured from swatches on the skin sheet, so no extra draw passes. Watches go on the left arm, bracelets on the right.

## Blockers
None. Note: the NVIDIA driver was updated without a reboot, so client checks use software rendering until the machine restarts.
