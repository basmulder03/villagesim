Checked 2027-01-01.

- NeoForge: 1.21.1 -> 21.1.269; 26.3 -> 26.3.0.122 (https://maven.neoforged.net/api/maven/versions/releases/net/neoforged/neoforge)
- ModDevGradle 2.0.152 (https://plugins.gradle.org/plugin/net.neoforged.moddev); 26.3 support not stated in docs, but backup-main built 26.3 with 2.0.148.
- Stonecutter 0.10.2 (https://plugins.gradle.org/plugin/dev.kikugie.stonecutter). Settings block and build tasks NOT VERIFIED: the docs site did not render.
- Gradle docs show 9.9.4; Java 25 needs 9.1.0+ (https://docs.gradle.org/current/userguide/compatibility.html)
- Only Java 21 is installed system-wide. Java 25 must come from a Gradle toolchain (foojay resolver).
