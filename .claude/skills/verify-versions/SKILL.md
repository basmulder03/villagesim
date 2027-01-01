---
name: verify-versions
description: Use before marking a task or story Done: build and test both Minecraft versions.
---

1. `./gradlew build` builds and unit-tests both versions (`versions/<v>/build/libs/`).
2. `./gradlew :1.21.1:runGameTestServer :26.3:runGameTestServer` runs the GameTests.
3. Dedicated server: `timeout 300 ./gradlew :<v>:runServer`, then check `run/<v>/server/logs/latest.log` for `Done (`. Dev runs skip the EULA, so the server keeps running: stop it by PID.

Gradle itself runs on Java 25 (`gradle/gradle-daemon-jvm.properties`).
4. Persistence across a restart: `python3 tools/restart_check.py <v> "villagesim village create X" "villagesim village list"`, then run it again with only the list command.
5. Debug view, when drawing changed: `python3 tools/view_check.py <v> out.png` and look at the picture (needs an unlocked screen).
