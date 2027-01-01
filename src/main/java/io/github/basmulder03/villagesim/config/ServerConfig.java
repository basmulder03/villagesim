package io.github.basmulder03.villagesim.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Server settings, in {@code config/}: {@code villagesim-server.toml} (1.21.1), {@code villagesim-synced.toml} (26.3). */
public final class ServerConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue CONVERT_VANILLA_VILLAGERS;

    public static final ModConfigSpec.IntValue CLAIM_RADIUS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        CONVERT_VANILLA_VILLAGERS = builder
                .comment("Replace every vanilla villager with a mod villager, including cured zombie villagers.")
                .define("convertVanillaVillagers", true);
        CLAIM_RADIUS = builder
                .comment("Chunks claimed in every direction around a new town hall.")
                .defineInRange("claimRadius", 2, 0, 16);
        SPEC = builder.build();
    }

    private ServerConfig() {
    }
}
