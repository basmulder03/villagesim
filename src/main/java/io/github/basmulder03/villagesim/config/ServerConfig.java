package io.github.basmulder03.villagesim.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Server settings, in {@code config/}: {@code villagesim-server.toml} (1.21.1) or {@code villagesim-synced.toml}. */
public final class ServerConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue CONVERT_VANILLA_VILLAGERS;

    public static final ModConfigSpec.IntValue CLAIM_RADIUS;
    public static final ModConfigSpec.BooleanValue WORN_PATHS;
    public static final ModConfigSpec.IntValue MAX_ROOM_SIZE;
    public static final ModConfigSpec.BooleanValue RAIDS;
    public static final ModConfigSpec.IntValue RAID_EVERY_DAYS;
    public static final ModConfigSpec.BooleanValue CHILDREN;
    public static final ModConfigSpec.IntValue BIRTH_CHANCE;
    public static final ModConfigSpec.IntValue CHILD_DAYS;
    public static final ModConfigSpec.IntValue LIFESPAN_DAYS;
    public static final ModConfigSpec.BooleanValue REQUIRE_SCHOOLING;
    public static final ModConfigSpec.ConfigValue<String> COMMUNITY_URL;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        CONVERT_VANILLA_VILLAGERS = builder
                .comment("Replace every vanilla villager with a mod villager, including cured zombie villagers.")
                .define("convertVanillaVillagers", true);
        CLAIM_RADIUS = builder
                .comment("Chunks claimed in every direction around a new town hall.")
                .defineInRange("claimRadius", 2, 0, 16);
        MAX_ROOM_SIZE = builder
                .comment("Largest free space, in blocks, that still counts as one closed room.")
                .defineInRange("maxRoomSize", 4096, 16, 32768);
        WORN_PATHS = builder
                .comment("Grass in village claims that is walked a lot wears into paths, which walk faster.")
                .define("wornPaths", true);
        RAIDS = builder
                .comment("Monsters raid loaded villages of three or more villagers. Not on peaceful.")
                .define("raids", true);
        RAID_EVERY_DAYS = builder
                .comment("A raid comes on the night of every such day.")
                .defineInRange("raidEveryDays", 5, 1, 1000);
        CHILDREN = builder
                .comment("Couples in a home with a free bed have children.")
                .define("children", true);
        BIRTH_CHANCE = builder
                .comment("Chance in percent, each day, of a child in a home that could have one.")
                .defineInRange("birthChance", 20, 0, 100);
        CHILD_DAYS = builder
                .comment("Days it takes a child to grow up.")
                .defineInRange("childDays", 3, 1, 1000);
        LIFESPAN_DAYS = builder
                .comment("Days an adult lives before dying of old age, give or take a fifth. 0 turns it off.")
                .defineInRange("lifespanDays", 200, 0, 10000);
        REQUIRE_SCHOOLING = builder
                .comment("Skilled jobs (guard, cook, builder, blacksmith, priest, librarian) need school first.",
                        "Operators are not held to this.")
                .define("requireSchooling", true);
        COMMUNITY_URL = builder
                .comment("Address of a community building server, such as http://127.0.0.1:8000. Empty turns it off.")
                .define("communityUrl", "");
        SPEC = builder.build();
    }

    private ServerConfig() {
    }
}
