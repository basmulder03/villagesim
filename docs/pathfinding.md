# Pathfinding and performance

Villagers plan a coarse route over a village graph and search block by block only for the next stretch. All logic runs on the server.

## Village graph (hierarchical A\*)

1. Each 16×16×16 chunk section is split by flood fill into regions of connected walkable space.
2. Doors, gates, stairs, ladders and region borders become portal nodes.
3. Edges between portals store a travel cost. Roads are cheaper, and water or danger costs more.
4. A\* over the portals gives the route. Its distance estimate is scaled to the cheapest block cost, so it never overestimates.
5. Local A\* finds the exact blocks for one leg, just before the villager walks it.

## Elephant paths

The ground wears where people walk most, and worn paths give a speed bonus. Traffic from both villagers and players counts.

| Ground | Light use | Heavy use |
| --- | --- | --- |
| Grass | Trampled grass | Dirt path |
| Sand | Footprints | Packed sand |
| Snow | Footprints | Packed snow |
| Forest floor | Flattened leaves and moss | Bare dirt track |

- **Bonus (proposed):** 10% faster on light paths and 20% on heavy ones, also for the player.
- **Routing:** worn blocks cost less, so villagers prefer them and strengthen them. The distance estimate accounts for the cheapest path cost.
- **Recovery:** unused paths slowly grow back.
- **Paving:** you can turn a popular path into a paved road, which is faster still and never grows back.
- **Limits:** only inside village claims. Farmland, player-built floors and decorations never change. It can be switched off in the config.
- **Performance:** only walked blocks are counted, and ground and route costs update once per in-game day.

## Reusing work

- **Flow fields:** for busy destinations (storage, tavern, school), one Dijkstra search over the graph gives every region its next step. All villagers share it.
- **Route cache:** results are stored per start and target region, with the region versions they used.
- **Local updates:** a block change marks its section as changed. Changed sections are rebuilt together, within a time budget.

## Keeping the server fast

- **Queue and budget:** path requests share a fixed number of milliseconds per tick, divided fairly between villages.
- **Background searches:** threads work on an immutable copy of walkability data, never on the live world. The server checks the result before using it.
- **Staggering:** villagers think on different ticks, not all at once.
- **Level of detail:** near a player, villagers walk normally. Far from players, they move along the graph without block searches. Unloaded villages use the history simulation.
- **Congestion:** villagers queue at doors and narrow passages. A stuck villager replans, and teleporting is the last resort.

## Multiplayer and multiple villages

- Each village has its own saved data, graph, treasury and permissions (owner, member, visitor).
- A player can own several villages and has one wallet across them.
- Only players near a village receive its villager updates. Menu data is sent when opened.
- Claiming land does not force chunks to stay loaded.
- Building downloads from the web app happen once per server.

## Targets to test

These are starting targets, measured with the spark profiler: 500 loaded villagers across several villages, with the mod using under 10 ms of the 50 ms tick.
