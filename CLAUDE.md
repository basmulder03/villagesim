# Village mod (placeholder name)

NeoForge village simulation for Minecraft 1.21.1 (Java 21) and 26.3 (Java 25), one codebase with Stonecutter.

- Start: `docs/sprints/` (latest file), then ask the `librarian` agent which memory applies.
- No external mod dependencies. Every system ships a debug layer (see story 1.4).
- Specs: `docs/design.md`, `docs/pathfinding.md`, `docs/backlog.md`.
- Skills: `source-first` before any API, `sprint-tracking` on state changes, `verify-versions` before Done.
- A question for the owner never stops the run: log it under Blockers and take the next unblocked task.
- The `backup-main` branch is an earlier attempt: ideas only. It holds third-party material (TekTopia jar, converted Sim-U-Kraft buildings); never copy code or assets from it without checking they are original.
- Before committing: `./gradlew checkstyleMain checkstyleTest` must pass (`git config core.hooksPath .githooks` runs it for you).
- Stop only processes you started. Never kill all Java processes (the owner's IDE is Java).
