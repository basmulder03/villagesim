# Sprint 11: E9 Community buildings, local only

Status: done, except publishing.

| Id | Item | State |
| --- | --- | --- |
| **9.1** | **Local web app: upload, checks, review, manifest** (`web/`) | Done |
| **9.2** | **Mod sync** (`communityUrl`, off by default) | Done |
| **9.3** | **Publishing: accounts, reviewer role, limits, HTTPS, backups** | Waits for the owner |

## Decisions
- Owner, 2027-01-02: build it, local only; not online until they decide where it is published.
- SQLite instead of the suggested PostgreSQL, and no accounts: it refuses everything but localhost, and cross-site posts.
- Uploads: one structure `.nbt` per level, door in the north wall, at most 24 blocks a side, allow-listed blocks only; entities and block data are dropped. The mod checks shape and blocks again.

## Blockers
- 9.3 needs the owner to say where it is published.
