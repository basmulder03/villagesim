package io.github.basmulder03.villagesim.village.data;

import io.github.basmulder03.villagesim.village.Village;
import java.util.List;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;

/** The saved form of a village. Add a migration step here whenever the layout changes. */
public final class VillageFormat {
    public static final Migrations MIGRATIONS = new Migrations(List.of());

    private VillageFormat() {
    }

    public static CompoundTag write(Village village) {
        CompoundTag tag = (CompoundTag) Village.CODEC.encodeStart(NbtOps.INSTANCE, village).getOrThrow();
        tag.putInt(Migrations.VERSION_KEY, MIGRATIONS.currentVersion());
        return tag;
    }

    /** Never throws: unreadable data gives empty, so the caller can leave the file alone. */
    public static Optional<Village> read(CompoundTag tag) {
        try {
            return MIGRATIONS.upgrade(tag).flatMap(upgraded -> Village.CODEC.parse(NbtOps.INSTANCE, upgraded).result());
        } catch (RuntimeException e) {
            return Optional.empty(); // a migration step met data it did not expect
        }
    }
}
