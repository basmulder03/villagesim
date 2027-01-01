package io.github.basmulder03.villagesim.village.data;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;

/** The saved form of the list of villages. */
final class VillageIndex {
    static final Migrations MIGRATIONS = new Migrations(List.of());
    private static final Codec<List<UUID>> IDS = UUIDUtil.CODEC.listOf().fieldOf("villages").codec();

    private VillageIndex() {
    }

    static CompoundTag write(List<UUID> ids) {
        CompoundTag tag = (CompoundTag) IDS.encodeStart(NbtOps.INSTANCE, ids).getOrThrow();
        tag.putInt(Migrations.VERSION_KEY, MIGRATIONS.currentVersion());
        return tag;
    }

    /** Empty for a broken list or one written by a newer mod. */
    static Optional<List<UUID>> read(CompoundTag tag) {
        return MIGRATIONS.upgrade(tag).flatMap(upgraded -> IDS.parse(NbtOps.INSTANCE, upgraded).result());
    }
}
