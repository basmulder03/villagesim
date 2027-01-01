# Sprint 04: E4 Storage, requests and basic economy

Status: in progress.

| Id | Item | State |
| --- | --- | --- |
| **4.1** | **I can request items and get them delivered** | Done |
| 4.1a | Meals as the first request: hunger, courier delivery, self-fetch, GameTest and unit test | Done |
| 4.1b | Sub-requests (cook, farmer) and player fallback: message to the owner, `/villagesim village requests`, debug layer `requests` | Done |
| **4.2** | **I earn a salary and buy what I need** | To do |
| **4.3** | **I can sell surplus and collect money** | To do |
| **4.4** | **Unpaid salaries have consequences** | To do |

## Decisions
- A villager wants a meal 12000 loaded ticks after the last one. What counts is the item tag `villagesim:meals`. Going hungry has no penalty yet.
- Requests are not saved: a hungry villager is the request (`since_meal` is saved with the villager), so none can go stale and the village format is unchanged.
- A courier on duty delivers; otherwise the villager walks to the storage. A player can also hand a hungry villager a meal.
- Meals are the only request so far. Tools and materials follow with buying (4.2) and the builder (E6).

## Blockers
None.
