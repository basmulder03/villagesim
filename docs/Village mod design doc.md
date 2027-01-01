# Village mod design doc

Dec 31, 2026 · @Bas Mulder

## Concept

A NeoForge mod that replaces vanilla villagers with working villagers who run their own village economy. You build the first buildings; an architect or builder can later build for others.

- **Platform:** NeoForge for Minecraft 1.21.1 and newer, from one codebase with a jar per version. The first targets are 1.21.1 (Java 21) and 26.3 (Java 25).
- **Villager model:** based on the vanilla villager, with two separate arms that can hold tools and items.
- **Replacement:** vanilla villages become mod villages, and every villager, including cured zombies, is a mod villager.

## Development rules

- **Animation:** every entity is animated very thoroughly, including walking, idling, working with its tool, carrying, eating, sleeping, talking, fighting and mourning.
- **Who codes:** AI agents write all the code.
- **Documentation first:** an agent always reads the current documentation for the target version before using an API or tool. It does not rely on memory, because its training data may be outdated.
- **Quality:** follow Java best practices and Minecraft modding best practices.
- **Tracking:** each sprint has a Markdown file with the state of its stories and tasks. The sprint finishes when that work is finished.

## Core systems

### Jobs (TekTopia)

Profession tokens assign jobs, and villagers level up by working. Structure tokens turn a player-built room into a home, workshop or storage, and the mod checks its requirements.

### Building

The village never builds on its own. It shows what it lacks, such as beds or a farm, and you decide. You build it yourself, or order an architect or builder to build or upgrade from a blueprint.

### Building types and recognition

| Group | Types (proposed) | Typical requirements |
| --- | --- | --- |
| Civic | Town hall, storage, tavern, library, school, university | Room size, desks or shelves, containers |
| Homes | Small, family, large | A bed per resident, door, light |
| Food | Farm, barn, fishery, bakery, butcher, kitchen | Work station, storage |
| Craft and industry | Smithy, carpentry, mason, tailor, mine, lumber yard | Work station, storage |
| Defence | Guard post, barracks, walls and gates | Beds or lookout point |
| Faith and memory | Church, cemetery | Altar, or grave plots |
| Trade and travel | Market, stable, harbour | Stalls or docks |

When you mark a building, a glowing outline sweeps up from the floor. The roof and near walls then turn see-through for a few seconds, with beds and work stations highlighted. Missing requirements show in red. This is only a visual effect, so no blocks change.

### Requests and storage (MineColonies)

1. A villager needs an item and files a request.
2. If the central storage has it, the villager buys it and it is delivered.
3. If not, a villager who can make it gets a crafting or gathering job, with sub-requests for ingredients.
4. If nobody can, the player is asked.

### Economy

All money is virtual: balances, not coin items.

- **Villagers** have their own wallet, earn a salary and buy food, tools and other needs.
- **Skill:** salary and hiring cost rise with skill in that profession, so a master smith costs more than a novice.
- **Treasury:** pays salaries and building work, and receives purchases from storage, rent and taxes.
- **Outside trade:** money enters when a merchant buys surplus villager-made goods, and leaves through imports.

### Wallets, loans and unpaid salaries

The player has a personal wallet, separate from the village treasury.

| Loan | From | To | Terms |
| --- | --- | --- | --- |
| Village loan | Virtual bank | Treasury | Up to a set limit, paid back with interest |
| Personal loan | Virtual bank | Player | High interest |
| Player loan | Player’s wallet | Treasury | Paid back from the treasury |

When the treasury can’t pay salaries, the reaction depends on the job. Unpaid amounts are recorded as debt to the villager and paid off once there is money again.

| Proposed reaction | Jobs |
| --- | --- |
| Keep working at reduced efficiency | Farmer, cook, guard, healer, miner, lumberjack |
| Strike | Builder, architect, blacksmith, bard |

### Reputation and villager items (Millénaire + TekTopia)

Items produced by villagers carry a hidden “villager-made” tag. Giving villagers untagged items lowers happiness, and doing it often lowers your reputation. Reputation, earned by trading and helping, unlocks tokens and building levels.

## Job catalogue

This is a proposed list. Jobs are defined in datapack files where possible, so adding one needs little or no code. The normal jobs come first.

| Category | Job | What they do |
| --- | --- | --- |
| Normal | Farmer, rancher, fisher | Food and raw materials |
| Normal | Lumberjack, miner | Wood, stone, ore |
| Normal | Cook, baker, butcher | Meals |
| Normal | Blacksmith, carpenter, mason, tailor | Tools, building parts, clothing |
| Normal | Builder, architect, courier | Construction and delivery |
| Normal | Guard, healer, teacher, bard | Safety, health, training, happiness |
| Normal | Shopkeeper | Runs market stalls |
| Magical | Alchemist | Potions |
| Magical | Enchanter | Enchants tools and armour |
| Magical | Druid | Speeds up crops and breeds animals |
| Magical | Warden | Protects against the necromancer’s undead |
| Technical | Engineer | Redstone contraptions and village defences |
| Technical | Machinist | Sorting and automated production |
| Technical | Rail worker | Rails and minecart transport |
| Explorer | Scout | Finds resources and warns of raids |
| Explorer | Cartographer | Maps the area and other villages |
| Explorer | Adventurer | Expeditions for rare loot, with a risk of injury |
| Explorer | Sailor | Sea trade and defence against pirates |

More jobs are described below: librarian, professor, geologist and priest.

In a strike, food, safety, health and raw material jobs keep working slower, and the others stop.

## Villagers and education

- **Who:** male and female villagers, and children. Children are born to couples, live with their parents, go to school and grow into adults.
- **Education level:** decides which jobs a villager can take.
- **Skill level:** no maximum, raised by working. Each level takes more experience and adds less than the one before, so output and salary stay balanced.

| Education | Where | Staff | Opens up |
| --- | --- | --- | --- |
| None | — | — | Basic jobs such as farmer, lumberjack, courier |
| School | School | Teacher | Crafts, trade, guard |
| University | University | Professor | Architect, engineer, healer, magical jobs, geologist |

A **librarian** runs the library, which speeds up study and stores research books.

## Life, death and apprenticeship

- **Ageing:** villagers go from child to apprentice, adult and elder, then die. The lifespan is set in the config, and ageing also counts while a village is unloaded.
- **Apprenticeship:** a young villager works beside a master and learns faster. This passes skill on before the master dies.
- **Masters’ books:** an experienced villager can write a book that gives a successor a head start. The library keeps it.
- **Mourning:** family and friends work slower and are less happy for a few days.
- **Cemetery and church:** the dead get a grave with their name and job. A **priest** holds funerals and weddings, and shortens mourning.
- **Enchanted books:** the enchanter makes them, with better enchantments at higher skill.

## Mine replenishment

A **geologist** restores ore to the village mine, which would otherwise run out. It costs materials and a salary.

| Geologist skill | Ores restored (proposed) |
| --- | --- |
| 1–25 | Coal, copper |
| 26–50 | Also iron |
| 51–75 | Also gold, redstone, lapis |
| 76 and up | Also small amounts of diamond and emerald |

The amount per day also rises with skill.

## Other dimensions

Adventurers and other suitable jobs can go on expeditions to the Nether and the End, and to modded dimensions that are configured for it. Trips are simulated, so no extra chunks load. Skill and equipment decide the loot, duration and risk.

## Player skill tree

| Branch | Examples |
| --- | --- |
| Mayor | Larger claim, more villages, lower loan interest |
| Trader | Better prices, more merchant visits |
| Builder | Cheaper blueprints, faster builders |
| Scholar | Faster education and research |
| Defender | Stronger guards, earlier raid warnings |
| Explorer | Safer and richer expeditions |

Points come from village milestones and achievements.

## Achievements

Achievements use Minecraft advancements, generated from data so there can be hundreds. Each category has tiers.

- **Village:** population, buildings at maximum level, several villages
- **Economy:** treasury size, goods traded, loans paid off
- **People:** first child, first graduate, a master in every job
- **Defence:** raids survived, necromancer defeated, pirates repelled
- **Exploration:** expeditions, other dimensions, rare finds
- **Secret:** hidden challenges

## Village map

The town hall always shows a map with all buildings, their types and levels, and the paths. A **cartographer** adds the surrounding terrain, resources, other villages and live villager positions.

## Boats and planes

Boats come with the harbour and the sailor, for sea trade and pirates. Planes are left out for now. They need much extra work and do not fit the village setting.

## Decorative and functional items

These can be crafted or found in villages.

- **Decorative:** street lamps, benches, signs, banners, market awnings, statues, furniture
- **Functional:** notice board for requests and needs, village ledger for money and taxes, school desks, library shelves, market stall, mine support beams

## Trade and taxes

### Who buys and sells

| Channel | When | What it offers |
| --- | --- | --- |
| Travelling merchant | Every few days | Buys surplus, sells basic imports |
| Travelling market | A few times per season | Several traders, rare goods, tokens, hireable specialists |
| Village market stalls | Daily, once built | Villagers buy goods, visitors spend money |
| Caravans | After a cartographer finds another village | Bulk trade at better prices |

### Automatic selling

- Each item has a **keep amount**. Only stock above it is sold, and open requests are served first.
- You can set a minimum price or block an item from sale.
- Only villager-made goods can be sold.
- Selling a lot of one item lowers its price, which recovers over a few days.
- Proceeds go to the treasury, which repays overdue salaries first.

### Taxes

| Tax | Paid by | Collected |
| --- | --- | --- |
| Income tax | Villagers, on salary actually paid | With each salary |
| Sales tax | Buyer at a market stall | Per purchase |
| Rent | Residents of village homes | Daily |
| Stall fee | Visiting traders | Per visit |

You set the rates. Higher taxes bring in more but lower happiness.

## Territory, pathfinding and mining

- **Claiming:** the town hall claims a starting radius of chunks, and each new building extends it automatically.
- **Pathfinding:** two levels. A village-wide graph of roads, doors and regions picks the route, and short-range A\* walks each leg. Block changes rebuild only the affected region.
- **Performance:** routes are cached and shared, and long searches are spread over ticks or run off-thread on a world snapshot.
- **Miner:** digs a staircase from the mine building, then branch tunnels at set depths. Places supports and torches, seals water and lava, and sends ore to storage.

## Unloaded chunks

The village keeps a history of what each villager produced, used and earned per day. When it loads again, the mod applies those rates to the elapsed time, limited by available materials, money and storage space. Builder and miner progress is then placed in the world.

## Threats

Raids and a necromancer come first. Pirates can follow for coastal villages. Guards and defences decide the outcome. While a village is unloaded, damage and losses are capped, so it is never wiped out.

## Community building web app

Players upload `.nbt` structures, and the mod periodically fetches the approved ones.

- **Building sets:** one entry per building, with levels 1 to N. All levels share an anchor and orientation, so an upgrade only places the differences.
- **Upload checks:** size limit, allowed block list, required blocks per building type, and a material cost preview.
- **Safety:** uploads are untrusted. Strip entities, container contents and block data, reject command and structure blocks, and review before publishing.
- **Versions:** each building records the Minecraft version it needs. The mod only fetches ones its version can load, because newer blocks don’t exist in older releases.
- **Sync:** the mod reads a versioned manifest in the background, verifies file hashes and caches locally. It keeps working offline, and existing buildings stay on their version.
- **Suggested stack:** FastAPI, PostgreSQL and file storage for the structures.

## Build order

Each step is playable on its own. Multiplayer support and saved data per village are built in from step 1. Children, education, the geologist, dimensions, the skill tree, advancements and decorative items follow after step 10.

1. Multi-version project setup, villager replacement, model, town hall and claiming.
2. Structure tokens, profession tokens, farmer and lumberjack.
3. Central storage, requests, wallets and salaries.
4. Pathfinding, tested with 50+ villagers.
5. Builder with bundled blueprints and upgrades.
6. Miner.
7. Merchant trade, villager-made items and reputation.
8. Unloaded-chunk simulation.
9. Raids and necromancer.
10. Web app and mod sync.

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
