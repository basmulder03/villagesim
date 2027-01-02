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
        SPEC = builder.build();
    }

    private ServerConfig() {
    }
}
