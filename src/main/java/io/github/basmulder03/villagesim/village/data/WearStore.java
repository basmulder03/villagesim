package io.github.basmulder03.villagesim.village.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;

/** The ground the mod is counting or has changed, per dimension. */
public final class WearStore {
    /**
     * @param score traffic of the past days
     * @param stage 0 untouched; otherwise what the mod made of it, so it only ever restores its own work
     */
    public record Spot(BlockPos pos, int score, int stage) {
        static final Codec<Spot> CODEC = RecordCodecBuilder.create(spot -> spot.group(
                BlockPos.CODEC.fieldOf("pos").forGetter(Spot::pos),
                Codec.INT.fieldOf("score").forGetter(Spot::score),
                Codec.INT.fieldOf("stage").forGetter(Spot::stage))
                .apply(spot, Spot::new));
    }

    static final Migrations MIGRATIONS = new Migrations(List.of());
    private static final Codec<List<Spot>> SPOTS = Spot.CODEC.listOf().fieldOf("spots").codec();

    private WearStore() {
    }

    /** Empty when the file exists but cannot be read; it is then left alone. */
    public static Optional<List<Spot>> read(ServerLevel level) {
        Optional<CompoundTag> saved = TagData.read(level.getServer(), name(level));
        if (saved.isPresent()) {
            return read(saved.get());
        }
        return TagData.exists(level.getServer(), name(level)) ? Optional.empty() : Optional.of(List.of());
    }

    public static void write(ServerLevel level, List<Spot> spots) {
        TagData.write(level.getServer(), name(level), write(spots));
    }

    static CompoundTag write(List<Spot> spots) {
        CompoundTag tag = (CompoundTag) SPOTS.encodeStart(NbtOps.INSTANCE, spots).getOrThrow();
        tag.putInt(Migrations.VERSION_KEY, MIGRATIONS.currentVersion());
        return tag;
    }

    static Optional<List<Spot>> read(CompoundTag tag) {
        return MIGRATIONS.upgrade(tag).flatMap(upgraded -> SPOTS.parse(NbtOps.INSTANCE, upgraded).result());
    }

    private static String name(ServerLevel level) {
        //? if >=26.1 {
        /*String dimension = level.dimension().identifier().toString();
        *///?} else {
        String dimension = level.dimension().location().toString();
        //?}
        return "wear/" + dimension.replace(':', '_').replace('/', '_');
    }
}
