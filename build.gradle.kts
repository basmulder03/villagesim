plugins {
    `java-library`
    checkstyle
    id("net.neoforged.moddev")
}

val modId = property("mod_id") as String
val minecraft = stonecutter.current.version
val neoVersion = property("neo_version") as String

version = "${property("mod_version")}+$minecraft"
group = property("mod_group_id") as String
base.archivesName = modId

java.toolchain.languageVersion = JavaLanguageVersion.of(property("java_version") as String)

neoForge {
    version = neoVersion

    runs {
        register("client") {
            client()
            // -PjoinServer=host:port joins that server at once (tools/view_check.py).
            providers.gradleProperty("joinServer").orNull?.let { programArguments.addAll("--quickPlayMultiplayer", it) }
        }
        register("server") {
            server()
            programArgument("--nogui")
        }
        register("gameTestServer") { type = "gameTestServer" }
        configureEach {
            systemProperty("neoforge.enabledGameTestNamespaces", modId)
            gameDirectory = rootProject.file("run/$minecraft/$name")
        }
    }

    mods.register(modId) { sourceSet(sourceSets.main.get()) }
}

// Unit tests see Minecraft classes, so save data and other NBT code can be tested without a game.
neoForge.addModdingDependenciesTo(sourceSets.test.get())

repositories { mavenCentral() }

dependencies {
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

val modMetadata = tasks.register<ProcessResources>("generateModMetadata") {
    val values = mapOf(
        "mod_id" to modId,
        "mod_name" to project.property("mod_name"),
        "mod_version" to project.version,
        "mod_license" to project.property("mod_license"),
        "minecraft_version" to minecraft,
        "neo_version" to neoVersion,
    )
    inputs.properties(values)
    expand(values)
    from(rootProject.file("src/main/templates"))
    into(layout.buildDirectory.dir("generated/modMetadata"))
}
sourceSets.main { resources.srcDir(modMetadata) }
// Data whose format differs per version (tools/gen_data.py).
sourceSets.main { resources.srcDir(rootProject.file("versions/$minecraft/src/generated/resources")) }
neoForge.ideSyncTask(modMetadata)

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf("-Xlint:all,-processing,-serial", "-Werror"))
}
tasks.test { useJUnitPlatform() }

// Part of `build`, so CI enforces it; .githooks/pre-commit runs it before a commit.
checkstyle {
    toolVersion = "14.6.0"
    configFile = rootProject.file("config/checkstyle/checkstyle.xml")
    maxWarnings = 0
}

stonecutter {
    replacements.string(current.parsed >= "1.21.11") { replace("ResourceLocation", "Identifier") }
}
