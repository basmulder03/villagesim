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
| **2.3** | **I can found a village with a town hall** | To do |
| 2.3a | Town hall block, generated data | To do |
| 2.3b | Starting claim and expansion, no overlapping claims | To do |
| 2.3c | Schema 2 with a migration | To do |
| **2.4** | **Villages have owners and members** | To do |
| 2.4a | Owner, members, permissions, several villages per player | To do |

## Decisions
- Animation poses are computed by version-neutral code and blended by our own controller; each version's model only applies the angles. No AnimationDefinition, no library.

- Vanilla villagers are swapped on the tick after they appear (config `convertVanillaVillagers`). Their profession and trades are dropped, as the design replaces them. The wandering trader is left alone.
- Not carried over yet: zombies do not attack mod villagers and they cannot be zombified (threats are E8); children do not grow up (E10).
- 2.1 and 2.2 share one pull request: an entity without a renderer crashes clients.
- Looked at in the client on both versions: all actions, both sexes, a child. The walking cycle is only unit tested.

- Clothes are drawn as one pass per piece (up to six). If profiling shows it matters, combine them into one texture per outfit.
- Job themes (a smith's apron, a farmer's straw hat) arrive with jobs in E3 as further wardrobe files.

## Blockers
None. Note: the NVIDIA driver was updated without a reboot, so client checks use software rendering until the machine restarts.
