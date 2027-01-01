package io.github.basmulder03.villagesim.village.data;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.Optional;
import java.util.function.UnaryOperator;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;

/** Upgrades saved tags. Step {@code i} turns schema version {@code i + 1} into {@code i + 2}. */
public record Migrations(List<UnaryOperator<CompoundTag>> steps) {
    public static final String VERSION_KEY = "schema_version";

    public int currentVersion() {
        return steps.size() + 1;
    }

    /** Empty when the version is missing or unknown (for example written by a newer mod). */
    public Optional<CompoundTag> upgrade(CompoundTag saved) {
        int version = Codec.INT.fieldOf(VERSION_KEY).codec().parse(NbtOps.INSTANCE, saved).result().orElse(0);
        if (version < 1 || version > currentVersion()) {
            return Optional.empty();
        }
        CompoundTag tag = saved.copy();
        for (UnaryOperator<CompoundTag> step : steps.subList(version - 1, steps.size())) {
            tag = step.apply(tag);
        }
        tag.putInt(VERSION_KEY, currentVersion());
        return Optional.of(tag);
    }
}
