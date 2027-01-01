# Sprint 07: E7 Full economy and reputation

Status: done, with the parts of 7.4 under Decisions left for later.

| Id | Item | State |
| --- | --- | --- |
| **7.1** | **Prices change with supply** | Done |
| **7.2** | **Players have a reputation per village** | Done |
| **7.3** | **Village bank and player loans** | Done |
| **7.4** | **Market, sales tax and stall fees** | Done |
| **7.5** | **Villager-made items** | Done |

## Decisions
- 7.1: the merchant pays one percent less per lot of an item sold recently, never under half; each visit halves what it remembers (village schema 7).
- 7.2: feeding a hungry villager +2, hurting one -5, killing one -20 more; -30 or less is an outlaw, whose job tokens and building orders are refused (operators excepted); a bad name recovers a point a day (village schema 8). What friends and heroes get comes with the bank (7.3).
- 7.3: the treasury is the bank (`village loan [take|repay n]`). Limit 50 coins for a stranger, 200 friend, 500 hero, never over half the treasury; 2% a day until twice the loan; after 10 days 3 reputation lost a day (village schema 9).
- 7.5: what villagers harvest, fell, cook and mine carries `villagesim:villager_made` (tooltip "Villager-made"). The merchant buys only that; stock from players or from before this change stays. Handing a hungry villager other food still feeds them but earns no reputation (the design's penalty for it waits for happiness).
- 7.4: a market is a room with a chest and four wool. Off work, a villager buys one lot of surplus a day for the merchant's price plus 10% sales tax (at least 1); the visiting merchant pays 5 coins stall fee. Later: stalls with a shopkeeper, visitors, the travelling market, and caravans (these need the cartographer, E11).

## Blockers
None.
