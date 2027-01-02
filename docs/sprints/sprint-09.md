# Sprint 09: E10 Life and education

Status: E10 done.

| Id | Item | State |
| --- | --- | --- |
| **10.1** | **Children and ageing** | Done |
| **10.2** | **Death, mourning, cemetery, priest** | Done |
| **10.3** | **School and library (university moved to E12)** | Done |
| **10.4** | **Apprenticeship** | Done |
| **9** | **Community web app, local only (owner: not published until they decide)** | To do |

## Decisions
- E10 comes before E9: the owner said to skip E9 for now (2027-01-02), then that it may be built to run locally only.
- 10.1: once a day a home with a man, a woman, a free bed and food in storage has a 20% chance of a child (`birthChance`). Children grow up in 3 days; adults die after about 200 (`childDays`, `lifespanDays`), unloaded days included. Villagers that existed before start at age 0.
- 10.2: villagers get first names. A death makes parents, children and housemates mourn for 2 days (work takes twice as long) until a `priest` consoles them. With a `church` (lectern, 2 candles) the dead get a headstone and name sign in rows in front of its token: that is the cemetery, no separate building.
- 10.3: guard (and specialties), cook, builder, blacksmith, priest and librarian need school (`schooling` in the job file, `requireSchooling` in the config; operators are exempt). Children and the unemployed learn by day while a `teacher` works; a `librarian` with a library halves the time. University and professor wait for E12: no job they would unlock exists yet.
- 10.4: a villager working within 8 blocks of one of the same branch who is 2 levels higher learns twice as fast.

## Blockers
None.
