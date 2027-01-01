Checked 2027-01-01.

- NeoForge: 1.21.1 -> 21.1.269; 26.3 -> 26.3.0.122 (https://maven.neoforged.net/api/maven/versions/releases/net/neoforged/neoforge)
- ModDevGradle 2.0.152 (https://plugins.gradle.org/plugin/net.neoforged.moddev)
- Gradle docs show 9.9.4; Java 25 needs 9.1.0+ (https://docs.gradle.org/current/userguide/compatibility.html)
- Only Java 21 is installed system-wide. Java 25 must come from a Gradle toolchain (foojay resolver).
- Verified 2027-01-01: Stonecutter 0.10.2 needs Gradle on Java 25; Gradle 9.9.4 + ModDevGradle 2.0.152 builds both versions. In task config lambdas use `project.property`, not `property`.
