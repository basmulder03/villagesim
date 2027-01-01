package io.github.basmulder03.villagesim.village.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.basmulder03.villagesim.village.Village;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

class VillageFormatTest {
    private final Village village = new Village(UUID.randomUUID(), "Oakford", new BlockPos(1, -60, 3));

    @Test
    void writtenVillageReadsBack() {
        assertEquals(village, VillageFormat.read(VillageFormat.write(village)).orElseThrow());
    }

    @Test
    void newerOrBrokenDataIsRefused() {
        CompoundTag newer = VillageFormat.write(village);
        newer.putInt(Migrations.VERSION_KEY, VillageFormat.MIGRATIONS.currentVersion() + 1);
        assertTrue(VillageFormat.read(newer).isEmpty());
        assertTrue(VillageFormat.read(new CompoundTag()).isEmpty());
    }

    @Test
    void migrationsRunInOrderFromTheSavedVersion() {
        Migrations migrations = new Migrations(List.of(
                tag -> { tag.putString("log", "never"); return tag; },
                tag -> { tag.putString("log", "second"); return tag; }));
        CompoundTag saved = new CompoundTag();
        saved.putInt(Migrations.VERSION_KEY, 2);

        CompoundTag upgraded = migrations.upgrade(saved).orElseThrow();

        CompoundTag expected = new CompoundTag();
        expected.putString("log", "second");
        expected.putInt(Migrations.VERSION_KEY, 3);
        assertEquals(expected, upgraded);
        assertEquals(1, saved.size(), "the saved tag must not be changed");
    }
}
