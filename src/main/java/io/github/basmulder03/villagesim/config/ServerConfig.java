package io.github.basmulder03.villagesim.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Server settings, in {@code config/}: {@code villagesim-server.toml} (1.21.1), {@code villagesim-synced.toml} (26.3). */
public final class ServerConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue CONVERT_VANILLA_VILLAGERS;

    public static final ModConfigSpec.IntValue CLAIM_RADIUS;
    public static final ModConfigSpec.BooleanValue WORN_PATHS;
    public static final ModConfigSpec.IntValue MAX_ROOM_SIZE;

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
        SPEC = builder.build();
    }

    private ServerConfig() {
    }
}
