# Sprint 04: E4 Storage, requests and basic economy

Status: done.

| Id | Item | State |
| --- | --- | --- |
| **4.1** | **I can request items and get them delivered** | Done |
| 4.1a | Meals as the first request: hunger, courier delivery, self-fetch, GameTest and unit test | Done |
| 4.1b | Sub-requests (cook, farmer) and player fallback: message to the owner, `/villagesim village requests`, debug layer `requests` | Done |
| **4.2** | **I earn a salary and buy what I need** | Done |
| 4.2a | Village treasury and transaction log (schema 4), villager and player wallets, daily salary, paid meals, commands | Done |
| **4.3** | **I can sell surplus and collect money** | Done |
| 4.3a | Travelling merchant, sell prices and keep amounts (data and command, schema 5) | Done |
| 4.3b | Income tax, homes with one resident per bed, rent | Done |
| **4.4** | **Unpaid salaries have consequences** | Done |
| 4.4a | Salary owed by the treasury, repaid when there is money, slower work or strike per job, owner warned daily | Done |

## Decisions
- A villager wants a meal 12000 loaded ticks after the last one. What counts is the item tag `villagesim:meals`. Going hungry has no penalty yet.
- Requests are not saved: a hungry villager is the request (`since_meal` is saved with the villager), so none can go stale and the village format is unchanged.
- A courier on duty delivers; otherwise the villager walks to the storage. A player can also hand a hungry villager a meal.
- Meals are the only request so far. Tools and materials follow with buying (4.2) and the builder (E6).

- A new village, and one from an earlier save, starts with 500 coins. Salaries a day: courier 8, farmer, lumberjack and cook 10, guard 12, plus 1 per skill level. A meal costs 2; who has no coins eats free.
- A salary is paid after a day of loaded time, from the village the villager stands in. An empty treasury pays nothing; debts and strikes are 4.4.
- Players earn nothing until the merchant (4.3); operators can fill a wallet with `/villagesim wallet add`. Members deposit, only the owner withdraws.
- Open for the owner: these amounts.

- The merchant comes on the morning of every other day, when the storage holds something to spare, stays two minutes and buys from the chests. Prices are in `data/villagesim/trade`. Operators can call one with `/villagesim merchant`.
- `/villagesim village keep` lists and changes what the village holds on to.
- Money is collected with `/villagesim village treasury withdraw` (owner).
- Income tax is 10% of a salary, rounded; rent is 2 a day from a villager with a home. One resident per bed in a valid home.
- Open for the owner: prices, keep amounts, tax and rent.

- A salary the treasury cannot pay stays owed to the villager and is paid, partly if need be, as money comes in. Who is owed works at half speed; a job with `"strikes": true` stops instead (none yet; the builder will).

## Blockers
None.
