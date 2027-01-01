---
name: verify-versions
description: Use before marking a task or story Done: build and test both Minecraft versions.
---

1. `./gradlew build` builds and unit-tests both versions (`versions/<v>/build/libs/`).
2. `./gradlew :1.21.1:runGameTestServer :26.3:runGameTestServer` runs the GameTests.
3. Dedicated server: `timeout 300 ./gradlew :<v>:runServer`, then check `run/<v>/server/logs/latest.log` for `Done (`. Dev runs skip the EULA, so the server keeps running: stop it by PID.

Gradle itself runs on Java 25 (`gradle/gradle-daemon-jvm.properties`).
4. Saved data changed: `python3 tools/persistence_check.py` (restart, 1.21.1 to 26.3 world upgrade, damaged index).
5. Anything visible changed: `python3 tools/view_check.py <v> out.png [village|villagers]` and look at the picture (needs an unlocked screen). If the client cannot create a GL context (driver updated, no reboot yet), prefix `__GLX_VENDOR_LIBRARY_NAME=mesa LIBGL_ALWAYS_SOFTWARE=1`.
